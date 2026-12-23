package com.medicine.cloud.order.service;

import com.medicine.cloud.common.api.PageResult;
import com.medicine.cloud.common.exception.BusinessException;
import com.medicine.cloud.contract.account.AddressSnapshot;
import com.medicine.cloud.contract.catalog.SkuSnapshot;
import com.medicine.cloud.contract.inventory.InventoryLine;
import com.medicine.cloud.contract.inventory.InventoryReservationRequest;
import com.medicine.cloud.contract.inventory.InventoryReservationResponse;
import com.medicine.cloud.contract.order.OrderStatusCommand;
import com.medicine.cloud.contract.order.OrderDigest;
import com.medicine.cloud.order.client.AccountClient;
import com.medicine.cloud.order.client.CatalogClient;
import com.medicine.cloud.order.client.InventoryClient;
import com.medicine.cloud.order.entity.OrderEntity;
import com.medicine.cloud.order.entity.OrderItemEntity;
import com.medicine.cloud.order.entity.ShoppingCartEntity;
import com.medicine.cloud.order.mapper.OrderItemMapper;
import com.medicine.cloud.order.mapper.OrderMapper;
import com.medicine.cloud.order.mapper.ShoppingCartMapper;
import com.medicine.cloud.order.vo.CheckoutPreviewView;
import com.medicine.cloud.order.vo.OrderItemView;
import com.medicine.cloud.order.vo.OrderStatsView;
import com.medicine.cloud.order.vo.OrderView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class OrderApplicationService {
    private static final BigDecimal DELIVERY_FEE = new BigDecimal("5.00");
    private final OrderMapper orderMapper;
    private final OrderItemMapper itemMapper;
    private final ShoppingCartMapper cartMapper;
    private final AccountClient accountClient;
    private final CatalogClient catalogClient;
    private final InventoryClient inventoryClient;
    private final OrderPersistenceService persistenceService;
    private final OutboxService outboxService;

    public OrderApplicationService(OrderMapper orderMapper, OrderItemMapper itemMapper,
                                   ShoppingCartMapper cartMapper, AccountClient accountClient,
                                   CatalogClient catalogClient, InventoryClient inventoryClient,
                                   OrderPersistenceService persistenceService, OutboxService outboxService) {
        this.orderMapper = orderMapper;
        this.itemMapper = itemMapper;
        this.cartMapper = cartMapper;
        this.accountClient = accountClient;
        this.catalogClient = catalogClient;
        this.inventoryClient = inventoryClient;
        this.persistenceService = persistenceService;
        this.outboxService = outboxService;
    }

    public CheckoutPreviewView preview(Long userId) {
        List<CheckoutLine> lines = checkout(userId);
        BigDecimal goods = total(lines);
        BigDecimal fee = lines.isEmpty() ? BigDecimal.ZERO : DELIVERY_FEE;
        CheckoutPreviewView result = new CheckoutPreviewView();
        result.setItems(toItems(lines));
        result.setGoodsAmount(goods);
        result.setDeliveryFee(fee);
        result.setTotalAmount(goods.add(fee));
        return result;
    }

    public OrderView submit(Long userId, Long addressId, String idempotencyKey) {
        if (addressId == null) throw new BusinessException("ADDRESS_REQUIRED", "请选择收货地址");
        if (!StringUtils.hasText(idempotencyKey)) {
            throw new BusinessException("IDEMPOTENCY_KEY_REQUIRED", "下单幂等键不能为空");
        }
        OrderEntity existing = orderMapper.selectByIdempotency(userId, idempotencyKey);
        if (existing != null) return detail(userId, existing.getId());

        AddressSnapshot address = accountClient.address(userId, addressId);
        List<CheckoutLine> lines = checkout(userId);
        if (lines.isEmpty()) throw new BusinessException("CART_EMPTY", "请选择需要结算的商品");
        InventoryReservationResponse reservation = inventoryClient.reserve(reservation(idempotencyKey, lines));
        Long orderId = null;
        try {
            String orderNo = "MO" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                    + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            BigDecimal goods = total(lines);
            orderId = persistenceService.create(userId, orderNo, idempotencyKey, address, lines,
                    goods, DELIVERY_FEE, reservation.getReservationNo());
            inventoryClient.confirm(reservation.getReservationNo());
            persistenceService.markPaidAndAppendEvent(orderId, "ORDER_PAID");
            return detail(userId, orderId);
        } catch (Exception exception) {
            if (orderId == null) {
                try {
                    inventoryClient.release(reservation.getReservationNo(), "订单创建失败");
                } catch (Exception ignored) {
                    // The reconciliation job must handle an uncertain remote release result.
                }
            } else {
                persistenceService.markInventoryException(orderId, "库存确认结果待核对");
            }
            throw exception;
        }
    }

    public List<OrderView> list(Long userId, String status) {
        List<OrderView> result = new ArrayList<OrderView>();
        for (OrderEntity order : orderMapper.selectUserList(userId, normalizedStatus(status))) {
            result.add(toView(order));
        }
        return result;
    }

    public PageResult<OrderView> userPage(Long userId, String status, int current, int size) {
        int pageCurrent = Math.max(current, 1);
        int pageSize = Math.min(Math.max(size, 1), 100);
        String filter = normalizedStatus(status);
        List<OrderView> records = new ArrayList<OrderView>();
        for (OrderEntity order : orderMapper.selectUserPage(
                userId, filter, (pageCurrent - 1) * pageSize, pageSize)) {
            records.add(toView(order));
        }
        return new PageResult<OrderView>(pageCurrent, pageSize,
                orderMapper.countUserPage(userId, filter), records);
    }

    public OrderView detail(Long userId, Long orderId) {
        return toView(owned(userId, orderId));
    }

    private OrderEntity owned(Long userId, Long orderId) {
        OrderEntity order = orderMapper.selectOwned(userId, orderId);
        if (order == null) throw new BusinessException("ORDER_NOT_FOUND", "订单不存在");
        return order;
    }

    public List<OrderDigest> digests(OrderDigest.Query query) {
        if (query.userId == null || query.userId <= 0 || (query.orderId != null && query.orderId <= 0))
            throw new BusinessException("ORDER_NOT_FOUND", "订单不存在");
        if (query.orderId != null) owned(query.userId, query.orderId);
        List<OrderDigest> results = orderMapper.digests(query.userId, query.orderId);
        if (query.orderId == null) {
            for (OrderDigest choice : results) {
                choice.delivery = null;
                choice.refunded = false;
            }
        }
        return results;
    }

    public PageResult<OrderView> adminPage(String status, int current, int size) {
        int pageCurrent = Math.max(current, 1);
        int pageSize = Math.min(Math.max(size, 1), 100);
        String filter = normalizedStatus(status);
        List<OrderView> records = new ArrayList<OrderView>();
        for (OrderEntity order : orderMapper.selectAdminPage(
                filter, (pageCurrent - 1) * pageSize, pageSize)) {
            records.add(toView(order));
        }
        return new PageResult<OrderView>(pageCurrent, pageSize,
                orderMapper.countAdminPage(filter), records);
    }

    public OrderView adminDetail(Long orderId) {
        OrderEntity order = orderMapper.selectById(orderId);
        if (order == null) throw new BusinessException("ORDER_NOT_FOUND", "订单不存在");
        return toView(order);
    }

    @Transactional
    public OrderView prepare(Long orderId) {
        if (orderMapper.markPreparing(orderId) != 1) {
            throw new BusinessException("ORDER_STATE_INVALID", "只有待处理订单可以开始备货");
        }
        publish("ORDER_PREPARED", orderId);
        return adminDetail(orderId);
    }

    @Transactional
    public OrderView cancel(Long userId, Long orderId, String reason) {
        OrderEntity order = persistenceService.lockOwned(userId, orderId);
        if ("CANCELLED".equals(order.getStatus())) return detail(userId, orderId);
        if (!("PENDING_PROCESSING".equals(order.getStatus()) || "PREPARING".equals(order.getStatus()))
                || order.getRiderId() != null) {
            throw new BusinessException("ORDER_CANNOT_CANCEL", "当前订单状态不允许取消");
        }
        inventoryClient.restore(restoreRequest("CANCEL:" + orderId, orderId), "CANCEL_IN",
                reason == null ? "用户取消订单" : reason);
        orderMapper.markCancelled(orderId, reason);
        publish("ORDER_CANCELLED", orderId);
        return detail(userId, orderId);
    }

    @Transactional
    public OrderView refund(Long orderId, String reason) {
        OrderEntity order = orderMapper.selectById(orderId);
        if (order == null) throw new BusinessException("ORDER_NOT_FOUND", "订单不存在");
        if ("REFUNDED".equals(order.getPayStatus())) return toView(order);
        if (order.getRiderId() != null || "DELIVERING".equals(order.getStatus())) {
            throw new BusinessException("ORDER_CANNOT_REFUND", "配送中的订单不能直接退款");
        }
        inventoryClient.restore(restoreRequest("REFUND:" + orderId, orderId), "REFUND_IN", reason);
        orderMapper.markRefunded(orderId, reason);
        publish("ORDER_REFUNDED", orderId);
        return adminDetail(orderId);
    }

    public OrderView internalOrder(Long orderId) {
        return adminDetail(orderId);
    }

    public void internalStatus(Long orderId, OrderStatusCommand command) {
        int affected = orderMapper.updateDeliveryStatus(orderId, command.getStatus(),
                command.getDeliveryStatus(), command.isClearRider() ? 1 : 0,
                command.getRiderId(), command.getReason());
        if (affected != 1) throw new BusinessException("ORDER_NOT_FOUND", "订单不存在");
    }

    public OrderStatsView stats() {
        OrderStatsView result = new OrderStatsView();
        result.setTodayOrderCount(orderMapper.countTodayOrders());
        result.setTodaySalesAmount(orderMapper.sumTodayPaid());
        result.setPendingOrderCount(orderMapper.countPending());
        result.setDeliveringOrderCount(orderMapper.countDelivering());
        return result;
    }

    private List<CheckoutLine> checkout(Long userId) {
        List<CheckoutLine> lines = new ArrayList<CheckoutLine>();
        for (ShoppingCartEntity row : cartMapper.selectCheckout(userId)) {
            SkuSnapshot sku = catalogClient.sku(row.getSkuId());
            if (!sku.isSaleable() || row.getQuantity() < sku.getMinPurchaseQuantity()
                    || row.getQuantity() > sku.getMaxPurchaseQuantity()) {
                throw new BusinessException("CART_ITEM_INVALID", sku.getDrugName() + " 已失效或数量不合法");
            }
            lines.add(new CheckoutLine(sku, row.getQuantity()));
        }
        return lines;
    }

    private InventoryReservationRequest reservation(String key, List<CheckoutLine> lines) {
        InventoryReservationRequest request = new InventoryReservationRequest();
        request.setBusinessKey("ORDER:" + key);
        List<InventoryLine> items = new ArrayList<InventoryLine>();
        for (CheckoutLine line : lines) {
            items.add(new InventoryLine(line.getSku().getSkuId(), line.getQuantity()));
        }
        request.setLines(items);
        return request;
    }

    private InventoryReservationRequest restoreRequest(String key, Long orderId) {
        InventoryReservationRequest request = new InventoryReservationRequest();
        request.setBusinessKey(key);
        List<InventoryLine> lines = new ArrayList<InventoryLine>();
        for (OrderItemEntity item : itemMapper.selectByOrderId(orderId)) {
            lines.add(new InventoryLine(item.getSkuId(), item.getQuantity()));
        }
        request.setLines(lines);
        return request;
    }

    private List<OrderItemView> items(Long orderId) {
        List<OrderItemView> result = new ArrayList<OrderItemView>();
        for (OrderItemEntity entity : itemMapper.selectByOrderId(orderId)) result.add(toView(entity));
        return result;
    }

    private OrderView toView(OrderEntity entity) {
        OrderView view = new OrderView();
        view.setId(entity.getId());
        view.setOrderNo(entity.getOrderNo());
        view.setUserId(entity.getUserId());
        view.setStatus(entity.getStatus());
        view.setPayStatus(entity.getPayStatus());
        view.setPaymentMethod(entity.getPaymentMethod());
        view.setPaymentNo(entity.getPaymentNo());
        view.setPaymentTime(entity.getPaymentTime());
        view.setGoodsAmount(entity.getGoodsAmount());
        view.setDeliveryFee(entity.getDeliveryFee());
        view.setTotalAmount(entity.getTotalAmount());
        view.setReceiverName(entity.getReceiverName());
        view.setReceiverPhone(entity.getReceiverPhone());
        view.setDeliveryAddress(entity.getDeliveryAddress());
        view.setIdempotencyKey(entity.getIdempotencyKey());
        view.setInventoryReservationNo(entity.getInventoryReservationNo());
        view.setRiderId(entity.getRiderId());
        view.setDeliveryStatus(entity.getDeliveryStatus());
        view.setPrepareTime(entity.getPrepareTime());
        view.setCancelReason(entity.getCancelReason());
        view.setCancelTime(entity.getCancelTime());
        view.setRefundAmount(entity.getRefundAmount());
        view.setRefundReason(entity.getRefundReason());
        view.setRefundTime(entity.getRefundTime());
        view.setDeliveryExceptionReason(entity.getDeliveryExceptionReason());
        view.setRemark(entity.getRemark());
        view.setOrderTime(entity.getOrderTime());
        view.setCreateTime(entity.getCreateTime());
        view.setUpdateTime(entity.getUpdateTime());
        view.setVersion(entity.getVersion());
        view.setItemAmount(entity.getGoodsAmount());
        view.setConsignee(entity.getReceiverName());
        view.setPhone(entity.getReceiverPhone());
        view.setAddress(entity.getDeliveryAddress());
        view.setItems(items(entity.getId()));
        return view;
    }

    private OrderItemView toView(OrderItemEntity entity) {
        OrderItemView view = new OrderItemView();
        view.setId(entity.getId());
        view.setOrderId(entity.getOrderId());
        view.setSpuId(entity.getSpuId());
        view.setSkuId(entity.getSkuId());
        view.setDrugName(entity.getDrugNameSnapshot());
        view.setSpecification(entity.getSkuSnapshot());
        view.setUnitPrice(entity.getUnitPrice());
        view.setQuantity(entity.getQuantity());
        view.setSubtotalAmount(entity.getSubtotal());
        view.setCreateTime(entity.getCreateTime());
        return view;
    }

    private List<OrderItemView> toItems(List<CheckoutLine> lines) {
        List<OrderItemView> result = new ArrayList<OrderItemView>();
        for (CheckoutLine line : lines) {
            OrderItemView item = new OrderItemView();
            item.setSkuId(line.getSku().getSkuId());
            item.setSpuId(line.getSku().getSpuId());
            item.setDrugName(line.getSku().getDrugName());
            item.setSpecification(line.getSku().getSpecification());
            item.setUnitPrice(line.getSku().getSalePrice());
            item.setQuantity(line.getQuantity());
            item.setSubtotalAmount(line.getSku().getSalePrice()
                    .multiply(BigDecimal.valueOf(line.getQuantity())));
            result.add(item);
        }
        return result;
    }

    private BigDecimal total(List<CheckoutLine> lines) {
        BigDecimal total = BigDecimal.ZERO;
        for (CheckoutLine line : lines) {
            total = total.add(line.getSku().getSalePrice()
                    .multiply(BigDecimal.valueOf(line.getQuantity())));
        }
        return total;
    }

    private String normalizedStatus(String status) {
        return StringUtils.hasText(status) ? status.trim() : null;
    }

    private void publish(String type, Long orderId) {
        outboxService.append(type, orderId);
    }

    public static class CheckoutLine {
        private final SkuSnapshot sku;
        private final int quantity;

        public CheckoutLine(SkuSnapshot sku, int quantity) {
            this.sku = sku;
            this.quantity = quantity;
        }

        public SkuSnapshot getSku() { return sku; }
        public int getQuantity() { return quantity; }
    }
}

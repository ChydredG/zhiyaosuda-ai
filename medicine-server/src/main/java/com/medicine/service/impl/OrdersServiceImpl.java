package com.medicine.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.common.exception.BusinessException;
import com.medicine.mapper.DrugSkuMapper;
import com.medicine.mapper.DrugSpuMapper;
import com.medicine.mapper.OrderItemMapper;
import com.medicine.mapper.OrdersMapper;
import com.medicine.mapper.InventoryChangeMapper;
import com.medicine.mapper.DeliveryEventMapper;
import com.medicine.mapper.ShoppingCartMapper;
import com.medicine.mapper.UserAddressMapper;
import com.medicine.pojo.dto.OrderSubmitDTO;
import com.medicine.pojo.entity.DrugSku;
import com.medicine.pojo.entity.DrugSpu;
import com.medicine.pojo.entity.OrderItem;
import com.medicine.pojo.entity.Orders;
import com.medicine.pojo.entity.InventoryChange;
import com.medicine.pojo.entity.DeliveryEvent;
import com.medicine.pojo.entity.ShoppingCart;
import com.medicine.pojo.entity.UserAddress;
import com.medicine.pojo.vo.OrderPreviewVO;
import com.medicine.pojo.vo.PageVO;
import com.medicine.pojo.vo.UserOrderItemVO;
import com.medicine.pojo.vo.UserOrderVO;
import com.medicine.pojo.vo.DeliveryEventVO;
import com.medicine.service.OrdersService;
import com.medicine.service.support.OrderStatusMachine;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

/** 订单结算、查询、模拟支付和退款业务实现。 */
@Service
public class OrdersServiceImpl extends ServiceImpl<OrdersMapper, Orders> implements OrdersService {
    private static final BigDecimal DELIVERY_FEE = new BigDecimal("5.00");
    private static final long MAX_PAGE_SIZE = 100L;

    private final OrdersMapper ordersMapper;
    private final OrderItemMapper orderItemMapper;
    private final ShoppingCartMapper cartMapper;
    private final UserAddressMapper addressMapper;
    private final DrugSkuMapper skuMapper;
    private final DrugSpuMapper spuMapper;
    private final InventoryChangeMapper inventoryChangeMapper;
    private final DeliveryEventMapper deliveryEventMapper;

    public OrdersServiceImpl(OrdersMapper ordersMapper, OrderItemMapper orderItemMapper,
                             ShoppingCartMapper cartMapper, UserAddressMapper addressMapper,
                             DrugSkuMapper skuMapper, DrugSpuMapper spuMapper,
                             InventoryChangeMapper inventoryChangeMapper,
                             DeliveryEventMapper deliveryEventMapper) {
        this.ordersMapper = ordersMapper;
        this.orderItemMapper = orderItemMapper;
        this.cartMapper = cartMapper;
        this.addressMapper = addressMapper;
        this.skuMapper = skuMapper;
        this.spuMapper = spuMapper;
        this.inventoryChangeMapper = inventoryChangeMapper;
        this.deliveryEventMapper = deliveryEventMapper;
    }

    /** 读取选中购物车项并使用数据库中的最新价格、上下架状态和库存计算预览。 */
    @Override
    public OrderPreviewVO preview(Long userId) {
        return buildCheckout(userId).preview;
    }

    /** 在一个事务内校验地址与购物车、扣库存、落订单快照、模拟付款并清除已结算商品。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserOrderVO submit(Long userId, OrderSubmitDTO dto) {
        // 健壮性检查：根据前端生成的订单KEY，查库中是否已存在一样的订单
        Orders existing = ordersMapper.selectOne(new LambdaQueryWrapper<Orders>()
                .eq(Orders::getUserId, userId).eq(Orders::getIdempotencyKey, dto.getIdempotencyKey()).last("LIMIT 1"));
        if (existing != null) return toVo(existing);

        // 健壮性检查：鉴定用户下单地址
        UserAddress address = addressMapper.selectOne(new LambdaQueryWrapper<UserAddress>()
                .eq(UserAddress::getId, dto.getAddressId()).eq(UserAddress::getUserId, userId));
        if (address == null) throw new BusinessException("ADDRESS_NOT_FOUND", "收货地址不存在或无权使用");


        // 对用户所选购物车列表物品进行上锁，防止重复下单
        // 健壮性检查：/如果用户没有选择商品就点了结算
        List<ShoppingCart> lockedCarts = cartMapper.selectSelectedForUpdate(userId);
        existing = ordersMapper.selectOne(new LambdaQueryWrapper<Orders>()
                .eq(Orders::getUserId, userId).eq(Orders::getIdempotencyKey, dto.getIdempotencyKey()).last("LIMIT 1"));
        if (existing != null) return toVo(existing);
        if (lockedCarts == null || lockedCarts.isEmpty()) {
            throw new BusinessException("ORDER_CART_EMPTY", "请先选择要结算的商品");
        }
        Checkout checkout = buildCheckout(userId);
        LocalDateTime now = LocalDateTime.now();
        Orders order = Orders.builder().orderNo(generateOrderNo()).userId(userId)
                .status("PENDING_PROCESSING").orderSource("CART")
                .consignee(address.getConsignee()).phone(address.getPhone()).addressSnapshot(fullAddress(address))
                .itemAmount(checkout.preview.getItemAmount()).deliveryFee(checkout.preview.getDeliveryFee())
                .totalAmount(checkout.preview.getTotalAmount()).payStatus("PAID").payMethod("MOCK")
                .paymentNo("MOCK" + UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT))
                .paymentTime(now).refundAmount(BigDecimal.ZERO).userRemark(trimToNull(dto.getRemark()))
                .idempotencyKey(dto.getIdempotencyKey()).orderTime(now).version(0).build();
        ordersMapper.insert(order);
        for (CheckoutLine line : checkout.lines) {
            if (skuMapper.deductStock(line.sku.getId(), line.cart.getQuantity()) != 1) {
                throw new BusinessException("ORDER_STOCK_NOT_ENOUGH", line.name + " 库存不足，请刷新购物车");
            }
            OrderItem orderItem = OrderItem.builder().orderId(order.getId()).spuId(line.spu.getId())
                    .skuId(line.sku.getId()).drugName(line.name).skuSpecification(line.sku.getSpecification())
                    .approvalNumber(line.spu.getApprovalNumber()).manufacturer(line.spu.getManufacturer())
                    .otcType(line.spu.getOtcType()).unitPrice(line.sku.getSalePrice())
                    .quantity(line.cart.getQuantity()).subtotalAmount(line.subtotal).createTime(now).build();
            orderItemMapper.insert(orderItem);
            recordInventoryChange(orderItem, "SALE_OUT", -line.cart.getQuantity());
        }
        cartMapper.delete(new LambdaQueryWrapper<ShoppingCart>()
                .eq(ShoppingCart::getUserId, userId).eq(ShoppingCart::getSelected, 1));
        return toVo(order);
    }

    /** 按下单时间倒序返回当前用户的订单，并可按业务状态过滤。 */
    @Override
    public List<UserOrderVO> listByUser(Long userId, String status) {
        LambdaQueryWrapper<Orders> query = new LambdaQueryWrapper<Orders>()
                .eq(Orders::getUserId, userId).orderByDesc(Orders::getOrderTime).orderByDesc(Orders::getId);
        if (StringUtils.hasText(status)) query.eq(Orders::getStatus, status.trim());
        return ordersMapper.selectList(query).stream().map(this::toVo).collect(Collectors.toList());
    }

    /** 对用户订单执行数据库分页，避免订单增长后一次加载全部明细。 */
    @Override
    public PageVO<UserOrderVO> pageByUser(Long userId, long current, long size, String status) {
        long safeCurrent = Math.max(current, 1L);
        long safeSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);
        LambdaQueryWrapper<Orders> query = new LambdaQueryWrapper<Orders>()
                .eq(Orders::getUserId, userId)
                .orderByDesc(Orders::getOrderTime)
                .orderByDesc(Orders::getId);
        if (StringUtils.hasText(status)) query.eq(Orders::getStatus, status.trim());
        IPage<Orders> page = ordersMapper.selectPage(new Page<Orders>(safeCurrent, safeSize), query);
        return PageVO.<UserOrderVO>builder().current(page.getCurrent()).size(page.getSize()).total(page.getTotal())
                .pages(page.getPages()).records(page.getRecords().stream().map(this::toVo).collect(Collectors.toList())).build();
    }

    /** 校验订单归属后返回单个用户订单详情，防止越权读取。 */
    @Override
    public UserOrderVO detailByUser(Long userId, Long orderId) {
        Orders order = ordersMapper.selectOne(new LambdaQueryWrapper<Orders>()
                .eq(Orders::getId, orderId).eq(Orders::getUserId, userId));
        if (order == null) throw new BusinessException("ORDER_NOT_FOUND", "订单不存在或无权查看");
        return toVo(order);
    }

    /** 使用数据库分页，并在服务端组合订单号、收货人和手机号的模糊查询条件。 */
    @Override
    public PageVO<UserOrderVO> adminPage(long current, long size, String keyword, String status) {
        long safeCurrent = Math.max(current, 1L);
        long safeSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);
        QueryWrapper<Orders> query = new QueryWrapper<Orders>().orderByDesc("order_time", "id");
        if (StringUtils.hasText(keyword)) {
            String value = keyword.trim();
            query.and(wrapper -> wrapper.like("order_no", value).or().like("consignee", value).or().like("phone", value));
        }
        if (StringUtils.hasText(status)) query.eq("status", status.trim());
        IPage<Orders> page = ordersMapper.selectPage(new Page<Orders>(safeCurrent, safeSize), query);
        return PageVO.<UserOrderVO>builder().current(page.getCurrent()).size(page.getSize()).total(page.getTotal())
                .pages(page.getPages()).records(page.getRecords().stream().map(this::toVo).collect(Collectors.toList())).build();
    }

    /** 根据主键返回管理端订单详情，不存在时返回明确的业务错误。 */
    @Override
    public UserOrderVO adminDetail(Long orderId) {
        Orders order = ordersMapper.selectById(orderId);
        if (order == null) throw new BusinessException("ORDER_NOT_FOUND", "订单不存在");
        return toVo(order);
    }

    /** 锁定订单后将待处理状态推进到备货中，重复请求保持幂等。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserOrderVO prepare(Long orderId) {
        Orders order = ordersMapper.selectByIdForUpdate(orderId);
        if (order == null) throw new BusinessException("ORDER_NOT_FOUND", "订单不存在");
        if ("PREPARING".equals(order.getStatus())) return toVo(order);
        OrderStatusMachine.requireCanPrepare(order);
        order.setStatus("PREPARING");
        order.setPrepareTime(LocalDateTime.now());
        updateOrder(order);
        recordOrderEvent(order.getId(), "PREPARING", null, "ADMIN", null);
        return toVo(order);
    }

    /** 校验订单归属和状态后取消订单、完成模拟退款并逐项恢复库存。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserOrderVO cancelByUser(Long userId, Long orderId, String reason) {
        Orders order = ordersMapper.selectByIdForUpdate(orderId);
        if (order == null || !userId.equals(order.getUserId())) {
            throw new BusinessException("ORDER_NOT_FOUND", "订单不存在或无权操作");
        }
        if ("CANCELLED".equals(order.getStatus())) return toVo(order);
        OrderStatusMachine.requireCanCancel(order);
        for (OrderItem item : listItems(order.getId())) {
            if (skuMapper.restoreStock(item.getSkuId(), item.getQuantity()) != 1) {
                throw new BusinessException("INVENTORY_RESTORE_FAILED", "取消订单库存恢复失败，请联系客服");
            }
            recordInventoryChange(item, "CANCEL_IN", item.getQuantity());
        }
        LocalDateTime now = LocalDateTime.now();
        order.setStatus("CANCELLED");
        order.setCancelReason(reason.trim());
        order.setCancelTime(now);
        if ("PAID".equals(order.getPayStatus())) {
            order.setPayStatus("REFUNDED");
            order.setRefundAmount(order.getTotalAmount());
            order.setRefundReason("用户取消：" + reason.trim());
            order.setRefundTime(now);
        }
        updateOrder(order);
        recordOrderEvent(order.getId(), "CANCELLED", reason.trim(), "USER", userId);
        return toVo(order);
    }

    /** 对尚未进入配送的已支付订单执行模拟退款，恢复库存并记录完整退款信息。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserOrderVO refund(Long orderId, String reason) {
        Orders order = ordersMapper.selectByIdForUpdate(orderId);
        if (order == null) throw new BusinessException("ORDER_NOT_FOUND", "订单不存在");
        if ("REFUNDED".equals(order.getPayStatus())) return toVo(order);
        if (!"PAID".equals(order.getPayStatus())) throw new BusinessException("ORDER_NOT_PAID", "当前订单不是已支付状态");
        if (order.getRiderId() != null || StringUtils.hasText(order.getDeliveryStatus())) {
            throw new BusinessException("ORDER_ALREADY_DELIVERING", "订单已进入配送流程，不能直接退款");
        }
        for (OrderItem item : listItems(order.getId())) {
            if (skuMapper.restoreStock(item.getSkuId(), item.getQuantity()) != 1) {
                throw new BusinessException("INVENTORY_RESTORE_FAILED", "退款库存恢复失败，请人工核对");
            }
            recordInventoryChange(item, "REFUND_IN", item.getQuantity());
        }
        order.setStatus("REFUNDED");
        order.setPayStatus("REFUNDED");
        order.setRefundAmount(order.getTotalAmount());
        order.setRefundReason(reason.trim());
        order.setRefundTime(LocalDateTime.now());
        updateOrder(order);
        return toVo(order);
    }

    /** 使用数据库中的购物车、SKU 和 SPU 组装可信结算数据。 */
    private Checkout buildCheckout(Long userId) {
        List<ShoppingCart> carts = cartMapper.selectList(new LambdaQueryWrapper<ShoppingCart>().eq(ShoppingCart::getUserId, userId)
                .eq(ShoppingCart::getSelected, 1).orderByAsc(ShoppingCart::getId));
        if (carts == null || carts.isEmpty()) throw new BusinessException("ORDER_CART_EMPTY", "请先选择要结算的商品");
        List<CheckoutLine> lines = new ArrayList<CheckoutLine>();
        BigDecimal itemAmount = BigDecimal.ZERO;
        int itemCount = 0;
        for (ShoppingCart cart : carts) {
            DrugSku sku = skuMapper.selectById(cart.getSkuId());
            DrugSpu spu = sku == null ? null : spuMapper.selectById(sku.getSpuId());
            if (sku == null || spu == null || !Integer.valueOf(1).equals(sku.getStatus()) || !"ON_SALE".equals(spu.getStatus())) {
                throw new BusinessException("ORDER_ITEM_INVALID", "购物车中存在已下架或失效商品");
            }
            int available = sku.getStockQuantity() - sku.getLockedQuantity();
            if (available < cart.getQuantity()) throw new BusinessException("ORDER_STOCK_NOT_ENOUGH", displayName(spu) + " 库存不足");
            BigDecimal subtotal = sku.getSalePrice().multiply(BigDecimal.valueOf(cart.getQuantity()));
            lines.add(new CheckoutLine(cart, sku, spu, displayName(spu), subtotal));
            itemAmount = itemAmount.add(subtotal);
            itemCount += cart.getQuantity();
        }
        List<UserOrderItemVO> items = lines.stream().map(line -> UserOrderItemVO.builder()
                .spuId(line.spu.getId()).skuId(line.sku.getId()).drugName(line.name)
                .specification(line.sku.getSpecification()).unitPrice(line.sku.getSalePrice())
                .quantity(line.cart.getQuantity()).subtotalAmount(line.subtotal).build()).collect(Collectors.toList());
        BigDecimal deliveryFee = itemAmount.signum() == 0 ? BigDecimal.ZERO : DELIVERY_FEE;
        return new Checkout(lines, OrderPreviewVO.builder().items(items).itemCount(itemCount).itemAmount(itemAmount)
                .deliveryFee(deliveryFee).totalAmount(itemAmount.add(deliveryFee)).build());
    }

    /** 将订单实体及其商品快照转换为页面可直接使用的视图对象。 */
    private UserOrderVO toVo(Orders order) {
        List<UserOrderItemVO> items = listItems(order.getId()).stream().map(item -> UserOrderItemVO.builder()
                .id(item.getId()).spuId(item.getSpuId()).skuId(item.getSkuId()).drugName(item.getDrugName())
                .specification(item.getSkuSpecification()).unitPrice(item.getUnitPrice()).quantity(item.getQuantity())
                .subtotalAmount(item.getSubtotalAmount()).build()).collect(Collectors.toList());
        List<DeliveryEventVO> deliveryEvents = deliveryEventMapper.selectList(new QueryWrapper<DeliveryEvent>()
                        .eq("order_id", order.getId()).orderByAsc("create_time", "id")).stream()
                .map(event -> DeliveryEventVO.builder().eventType(event.getEventType()).reason(event.getReason())
                        .createTime(event.getCreateTime()).build()).collect(Collectors.toList());
        return UserOrderVO.builder().id(order.getId()).orderNo(order.getOrderNo()).userId(order.getUserId())
                .status(order.getStatus()).payStatus(order.getPayStatus()).payMethod(order.getPayMethod())
                .paymentNo(order.getPaymentNo()).consignee(order.getConsignee()).phone(order.getPhone())
                .address(order.getAddressSnapshot()).itemAmount(order.getItemAmount()).deliveryFee(order.getDeliveryFee())
                .totalAmount(order.getTotalAmount()).refundAmount(order.getRefundAmount()).refundReason(order.getRefundReason())
                .cancelReason(order.getCancelReason())
                .remark(order.getUserRemark()).riderId(order.getRiderId()).deliveryStatus(order.getDeliveryStatus())
                .orderTime(order.getOrderTime()).paymentTime(order.getPaymentTime()).refundTime(order.getRefundTime())
                .prepareTime(order.getPrepareTime()).completeTime(order.getCompleteTime()).cancelTime(order.getCancelTime())
                .items(items).deliveryEvents(deliveryEvents).build();
    }

    /** 查询指定订单的所有商品快照。 */
    private List<OrderItem> listItems(Long orderId) {
        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId).orderByAsc(OrderItem::getId));
        return items == null ? Collections.emptyList() : items;
    }

    /** 在订单事务内记录带唯一业务键的库存流水，便于审计并防止重复记账。 */
    private void recordInventoryChange(OrderItem item, String changeType, Integer changeQuantity) {
        String businessKey = changeType + ":ORDER:" + item.getOrderId() + ":ITEM:" + item.getId();
        inventoryChangeMapper.insert(InventoryChange.builder()
                .skuId(item.getSkuId()).orderId(item.getOrderId()).orderItemId(item.getId())
                .changeType(changeType).changeQuantity(changeQuantity).businessKey(businessKey)
                .operatorType("SYSTEM")
                .createTime(LocalDateTime.now()).build());
    }

    /** 写入订单处理事件，与配送事件合并为用户可见的时间线。 */
    private void recordOrderEvent(Long orderId, String eventType, String reason, String operatorType, Long operatorId) {
        deliveryEventMapper.insert(DeliveryEvent.builder().orderId(orderId).eventType(eventType).reason(reason)
                .operatorType(operatorType).operatorId(operatorId).createTime(LocalDateTime.now()).build());
    }

    /** 统一处理乐观锁冲突。 */
    private void updateOrder(Orders order) {
        if (ordersMapper.updateById(order) != 1) {
            throw new BusinessException("ORDER_UPDATE_CONFLICT", "订单状态已变化，请刷新后重试");
        }
    }

    /** 生成带时间前缀且足够避免碰撞的业务订单号。 */
    private String generateOrderNo() {
        return "ZY" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"))
                + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(Locale.ROOT);
    }

    /** 拼接结构化地址为不可变订单地址快照。 */
    private String fullAddress(UserAddress address) {
        return address.getProvinceName() + address.getCityName() + address.getDistrictName() + address.getDetail();
    }

    /** 优先使用商品名，无商品名时使用通用名。 */
    private String displayName(DrugSpu spu) {
        return StringUtils.hasText(spu.getTradeName()) ? spu.getTradeName() : spu.getGenericName();
    }

    /** 把空白备注规范化为 null。 */
    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    /** 结算过程中的完整内部数据。 */
    private static class Checkout {
        private final List<CheckoutLine> lines;
        private final OrderPreviewVO preview;
        private Checkout(List<CheckoutLine> lines, OrderPreviewVO preview) { this.lines = lines; this.preview = preview; }
    }

    /** 单条购物车商品在结算时解析出的数据库快照。 */
    private static class CheckoutLine {
        private final ShoppingCart cart;
        private final DrugSku sku;
        private final DrugSpu spu;
        private final String name;
        private final BigDecimal subtotal;
        private CheckoutLine(ShoppingCart cart, DrugSku sku, DrugSpu spu, String name, BigDecimal subtotal) {
            this.cart = cart; this.sku = sku; this.spu = spu; this.name = name; this.subtotal = subtotal;
        }
    }
}

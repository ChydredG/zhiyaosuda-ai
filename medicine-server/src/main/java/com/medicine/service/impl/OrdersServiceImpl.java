package com.medicine.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.common.constant.OrderConstant;
import com.medicine.common.constant.RiderConstant;
import com.medicine.common.exception.BusinessException;
import com.medicine.mapper.DrugSkuMapper;
import com.medicine.mapper.DrugSpuMapper;
import com.medicine.mapper.OrderItemMapper;
import com.medicine.mapper.OrdersMapper;
import com.medicine.mapper.RiderMapper;
import com.medicine.mapper.ShoppingCartMapper;
import com.medicine.mapper.UserAddressMapper;
import com.medicine.pojo.dto.OrderCreateDTO;
import com.medicine.pojo.entity.DrugSku;
import com.medicine.pojo.entity.DrugSpu;
import com.medicine.pojo.entity.OrderItem;
import com.medicine.pojo.entity.Orders;
import com.medicine.pojo.entity.Rider;
import com.medicine.pojo.entity.ShoppingCart;
import com.medicine.pojo.entity.UserAddress;
import com.medicine.pojo.vo.OrderItemVO;
import com.medicine.pojo.vo.OrderPreviewVO;
import com.medicine.pojo.vo.OrdersVO;
import com.medicine.pojo.vo.PageVO;
import com.medicine.service.OrdersService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 订单业务实现。
 *
 * <p>所有会改变订单、库存或骑手状态的方法都在本地事务中执行。订单状态只能通过专用动作
 * 推进，不能由前端任意覆盖。</p>
 */
@Service
public class OrdersServiceImpl extends ServiceImpl<OrdersMapper, Orders> implements OrdersService {

    /** 商品金额达到该值时免配送费。 */
    private static final BigDecimal FREE_DELIVERY_THRESHOLD = new BigDecimal("59.00");
    /** 未达到免配送门槛时收取的固定配送费。 */
    private static final BigDecimal DELIVERY_FEE = new BigDecimal("6.00");

    private final OrdersMapper ordersMapper;
    private final OrderItemMapper orderItemMapper;
    private final ShoppingCartMapper cartMapper;
    private final DrugSkuMapper skuMapper;
    private final DrugSpuMapper spuMapper;
    private final UserAddressMapper addressMapper;
    private final RiderMapper riderMapper;

    /** 注入订单流程所需的订单、明细、购物车、药品、地址和骑手 Mapper。 */
    public OrdersServiceImpl(OrdersMapper ordersMapper,
                             OrderItemMapper orderItemMapper,
                             ShoppingCartMapper cartMapper,
                             DrugSkuMapper skuMapper,
                             DrugSpuMapper spuMapper,
                             UserAddressMapper addressMapper,
                             RiderMapper riderMapper) {
        this.ordersMapper = ordersMapper;
        this.orderItemMapper = orderItemMapper;
        this.cartMapper = cartMapper;
        this.skuMapper = skuMapper;
        this.spuMapper = spuMapper;
        this.addressMapper = addressMapper;
        this.riderMapper = riderMapper;
    }

    /** 读取当前用户已选购物车，校验实时商品并计算结算预览金额。 */
    @Override
    public OrderPreviewVO preview(Long userId) {
        // 预览只读取实时数据，不锁库存；真正下单时必须再次完整校验。
        CheckoutContext checkout = buildCheckout(userId, false);
        return OrderPreviewVO.builder()
                .items(checkout.items.stream().map(this::toItemVo).collect(Collectors.toList()))
                .itemAmount(checkout.itemAmount)
                .deliveryFee(checkout.deliveryFee)
                .totalAmount(checkout.itemAmount.add(checkout.deliveryFee))
                .build();
    }

    /** 校验地址和购物车、锁定库存、创建模拟付款订单及明细，并清理已结算购物车项。 */
    @Override
    @Transactional
    public OrdersVO createOrder(Long userId, OrderCreateDTO dto) {
        // 相同用户和幂等键已成功下单时，直接返回原订单。
        Orders existing = findByIdempotencyKey(userId, dto.getIdempotencyKey());
        if (existing != null) return toVo(existing);

        // 地址 ID 必须属于当前登录用户，不能信任客户端传入的用户 ID。
        UserAddress address = addressMapper.selectOne(new LambdaQueryWrapper<UserAddress>()
                .eq(UserAddress::getId, dto.getAddressId())
                .eq(UserAddress::getUserId, userId));
        if (address == null) throw new BusinessException("ORDER_ADDRESS_NOT_FOUND", "收货地址不存在或无权使用");

        CheckoutContext checkout;
        try {
            checkout = buildCheckout(userId, true);
        } catch (BusinessException exception) {
            // 并发重试可能在首次预查后等待购物车锁；前一请求提交并清空购物车后，返回其订单。
            if ("ORDER_CART_EMPTY".equals(exception.getCode())) {
                existing = findByIdempotencyKey(userId, dto.getIdempotencyKey());
                if (existing != null) return toVo(existing);
            }
            throw exception;
        }
        // 先增加 locked_quantity，不立刻减少 stock_quantity；退款时即可安全释放预占库存。
        for (OrderItem item : checkout.items) {
            if (skuMapper.lockStock(item.getSkuId(), item.getQuantity()) != 1) {
                throw new BusinessException("ORDER_STOCK_NOT_ENOUGH", item.getDrugName() + "库存不足，请刷新购物车");
            }
        }

        LocalDateTime now = LocalDateTime.now();
        BigDecimal totalAmount = checkout.itemAmount.add(checkout.deliveryFee);
        // 本项目不调用真实支付渠道，订单落库时直接记录为 MOCK/PAID。
        Orders order = Orders.builder()
                .orderNo(generateOrderNo())
                .userId(userId)
                .status(OrderConstant.PENDING_PROCESSING)
                .orderSource("CART")
                .payStatus(OrderConstant.PAY_STATUS_PAID)
                .payMethod(OrderConstant.PAY_METHOD_MOCK)
                .consignee(address.getConsignee())
                .phone(address.getPhone())
                .addressSnapshot(fullAddress(address))
                .itemAmount(checkout.itemAmount)
                .deliveryFee(checkout.deliveryFee)
                .totalAmount(totalAmount)
                .paidAmount(totalAmount)
                .userRemark(trimToNull(dto.getUserRemark()))
                .refundAmount(BigDecimal.ZERO)
                .idempotencyKey(dto.getIdempotencyKey())
                .orderTime(now)
                .paymentTime(now)
                .version(0)
                .updateTime(now)
                .build();
        if (ordersMapper.insert(order) != 1) throw new BusinessException("ORDER_CREATE_FAILED", "订单创建失败");

        // 订单明细保存成交时快照，药品改名或调价不会影响历史订单。
        for (OrderItem item : checkout.items) {
            item.setOrderId(order.getId());
            item.setCreateTime(now);
            if (orderItemMapper.insert(item) != 1) throw new BusinessException("ORDER_ITEM_SAVE_FAILED", "订单明细保存失败");
        }
        // 只有订单和全部明细保存成功后，才在同一事务中清理已结算购物车项。
        cartMapper.deleteBatchIds(checkout.cartIds);
        return toVo(order);
    }

    /** 按状态分页查询当前用户自己的订单，并转换为包含明细的展示模型。 */
    @Override
    public PageVO<OrdersVO> listUserOrders(Long userId, long current, long size, String status) {
        LambdaQueryWrapper<Orders> wrapper = new LambdaQueryWrapper<Orders>()
                .eq(Orders::getUserId, userId)
                .eq(StringUtils.hasText(status), Orders::getStatus, status)
                .orderByDesc(Orders::getOrderTime)
                .orderByDesc(Orders::getId);
        return pageVo(page(new Page<Orders>(safePage(current), safeSize(size)), wrapper));
    }

    /** 校验订单归属后返回当前用户的订单详情。 */
    @Override
    public OrdersVO getUserOrder(Long userId, Long orderId) {
        Orders order = ordersMapper.selectOne(new LambdaQueryWrapper<Orders>()
                .eq(Orders::getId, orderId)
                .eq(Orders::getUserId, userId));
        if (order == null) throw orderNotFound();
        return toVo(order);
    }

    /** 锁定订单并校验归属，对配送前的已付款订单执行全额退款。 */
    @Override
    @Transactional
    public OrdersVO refundUserOrder(Long userId, Long orderId, String reason) {
        // 先锁订单，再校验归属和状态，防止用户退款与管理员操作发生竞争。
        Orders order = requireOrderForUpdate(orderId);
        if (!userId.equals(order.getUserId())) throw orderNotFound();
        return refund(order, reason);
    }

    /** 按关键字和状态分页查询管理端订单列表。 */
    @Override
    public PageVO<OrdersVO> listAdminOrders(long current, long size, String keyword, String status) {
        LambdaQueryWrapper<Orders> wrapper = new LambdaQueryWrapper<Orders>()
                .eq(StringUtils.hasText(status), Orders::getStatus, status)
                .and(StringUtils.hasText(keyword), nested -> nested
                        .like(Orders::getOrderNo, keyword)
                        .or().like(Orders::getConsignee, keyword)
                        .or().like(Orders::getPhone, keyword))
                .orderByDesc(Orders::getOrderTime)
                .orderByDesc(Orders::getId);
        return pageVo(page(new Page<Orders>(safePage(current), safeSize(size)), wrapper));
    }

    /** 根据订单 ID 返回管理端订单详情。 */
    @Override
    public OrdersVO getAdminOrder(Long orderId) {
        Orders order = ordersMapper.selectById(orderId);
        if (order == null) throw orderNotFound();
        return toVo(order);
    }

    /** 将待处理订单原子推进为备货中，并记录备货开始时间。 */
    @Override
    @Transactional
    public OrdersVO startPreparing(Long orderId) {
        // 条件更新再次限定旧状态，即使锁失效也不会发生非法跳转。
        Orders order = requireOrderForUpdate(orderId);
        requireStatus(order, OrderConstant.PENDING_PROCESSING, "只有待处理订单可以开始备货");
        LocalDateTime now = LocalDateTime.now();
        int updated = ordersMapper.update(null, new LambdaUpdateWrapper<Orders>()
                .eq(Orders::getId, orderId)
                .eq(Orders::getStatus, OrderConstant.PENDING_PROCESSING)
                .set(Orders::getStatus, OrderConstant.PREPARING)
                .set(Orders::getPrepareTime, now)
                .set(Orders::getUpdateTime, now));
        if (updated != 1) throw new BusinessException("ORDER_STATUS_CHANGED", "订单状态已变化，请刷新后重试");
        return toVo(ordersMapper.selectById(orderId));
    }

    /** 锁定订单和骑手，将空闲骑手指派给备货中订单并开始配送。 */
    @Override
    @Transactional
    public OrdersVO assignRider(Long orderId, Long riderId) {
        // 固定按“订单 → 骑手”的顺序加锁，降低并发指派时的死锁风险。
        Orders order = requireOrderForUpdate(orderId);
        requireStatus(order, OrderConstant.PREPARING, "只有备货中的订单可以指派骑手");
        Rider rider = riderMapper.selectByIdForUpdate(riderId);
        if (rider == null) throw new BusinessException("RIDER_NOT_FOUND", "骑手不存在");
        if (!RiderConstant.AVAILABLE.equals(rider.getStatus())) {
            throw new BusinessException("RIDER_NOT_AVAILABLE", "该骑手当前不可接单");
        }
        LocalDateTime now = LocalDateTime.now();
        // 先占用骑手；后续订单更新失败时，事务会一并回滚骑手状态。
        int riderUpdated = riderMapper.update(null, new LambdaUpdateWrapper<Rider>()
                .eq(Rider::getId, riderId)
                .eq(Rider::getStatus, RiderConstant.AVAILABLE)
                .set(Rider::getStatus, RiderConstant.DELIVERING)
                .set(Rider::getUpdateTime, now));
        if (riderUpdated != 1) throw new BusinessException("RIDER_STATUS_CHANGED", "骑手状态已变化，请重新选择");
        int orderUpdated = ordersMapper.update(null, new LambdaUpdateWrapper<Orders>()
                .eq(Orders::getId, orderId)
                .eq(Orders::getStatus, OrderConstant.PREPARING)
                .set(Orders::getStatus, OrderConstant.DELIVERING)
                .set(Orders::getRiderId, rider.getId())
                .set(Orders::getRiderName, rider.getName())
                .set(Orders::getRiderPhone, rider.getPhone())
                .set(Orders::getDeliveryProvider, "平台骑手")
                .set(Orders::getAssignTime, now)
                .set(Orders::getDeliveryTime, now)
                .set(Orders::getUpdateTime, now));
        if (orderUpdated != 1) throw new BusinessException("ORDER_STATUS_CHANGED", "订单状态已变化，请刷新后重试");
        return toVo(ordersMapper.selectById(orderId));
    }

    /** 完成配送、把锁定库存转为实际销售库存，并将骑手恢复为空闲。 */
    @Override
    @Transactional
    public OrdersVO completeOrder(Long orderId) {
        Orders order = requireOrderForUpdate(orderId);
        requireStatus(order, OrderConstant.DELIVERING, "只有配送中的订单可以完成");
        // 送达后将此前预占的库存转为实际销售库存，并累计销量。
        for (OrderItem item : listItems(orderId)) {
            if (skuMapper.completeSale(item.getSkuId(), item.getQuantity()) != 1) {
                throw new BusinessException("ORDER_STOCK_COMPLETE_FAILED", "订单库存扣减失败");
            }
        }
        LocalDateTime now = LocalDateTime.now();
        int updated = ordersMapper.update(null, new LambdaUpdateWrapper<Orders>()
                .eq(Orders::getId, orderId)
                .eq(Orders::getStatus, OrderConstant.DELIVERING)
                .set(Orders::getStatus, OrderConstant.COMPLETED)
                .set(Orders::getCompleteTime, now)
                .set(Orders::getUpdateTime, now));
        if (updated != 1) throw new BusinessException("ORDER_STATUS_CHANGED", "订单状态已变化，请刷新后重试");
        // 完成订单与释放骑手处于同一事务，避免出现骑手永久忙碌。
        releaseRider(order.getRiderId(), now);
        return toVo(ordersMapper.selectById(orderId));
    }

    /** 管理员锁定指定订单并复用统一退款流程。 */
    @Override
    @Transactional
    public OrdersVO refundAdminOrder(Long orderId, String reason) {
        return refund(requireOrderForUpdate(orderId), reason);
    }

    /** 执行配送前全额退款，释放订单明细对应的锁定库存并更新退款快照。 */
    private OrdersVO refund(Orders order, String reason) {
        // 当前只实现配送前全额退款；配送中和已完成订单应进入未来的人工售后流程。
        if (!OrderConstant.PAY_STATUS_PAID.equals(order.getPayStatus())) {
            throw new BusinessException("ORDER_ALREADY_REFUNDED", "该订单已退款或不可退款");
        }
        if (!OrderConstant.PENDING_PROCESSING.equals(order.getStatus())
                && !OrderConstant.PREPARING.equals(order.getStatus())) {
            throw new BusinessException("ORDER_REFUND_STATUS_INVALID", "只有待处理或备货中的订单可以退款");
        }
        // 每个 SKU 都使用带下限条件的原子 SQL，重复释放会返回 0 并使事务回滚。
        for (OrderItem item : listItems(order.getId())) {
            if (skuMapper.releaseLockedStock(item.getSkuId(), item.getQuantity()) != 1) {
                throw new BusinessException("ORDER_STOCK_RELEASE_FAILED", "退款释放库存失败");
            }
        }
        LocalDateTime now = LocalDateTime.now();
        int updated = ordersMapper.update(null, new LambdaUpdateWrapper<Orders>()
                .eq(Orders::getId, order.getId())
                .in(Orders::getStatus, OrderConstant.PENDING_PROCESSING, OrderConstant.PREPARING)
                .set(Orders::getStatus, OrderConstant.REFUNDED)
                .set(Orders::getPayStatus, OrderConstant.PAY_STATUS_REFUNDED)
                .set(Orders::getRefundAmount, order.getPaidAmount())
                .set(Orders::getRefundReason, reason.trim())
                .set(Orders::getRefundTime, now)
                .set(Orders::getUpdateTime, now));
        if (updated != 1) throw new BusinessException("ORDER_STATUS_CHANGED", "订单状态已变化，请刷新后重试");
        return toVo(ordersMapper.selectById(order.getId()));
    }

    /** 读取并校验已选购物车，生成订单明细快照和本次结算金额。 */
    private CheckoutContext buildCheckout(Long userId, boolean forUpdate) {
        // 创建订单使用 FOR UPDATE 锁购物车；普通预览只读取，减少不必要的锁竞争。
        List<ShoppingCart> carts = forUpdate
                ? cartMapper.selectSelectedForUpdate(userId)
                : cartMapper.selectList(new LambdaQueryWrapper<ShoppingCart>()
                        .eq(ShoppingCart::getUserId, userId)
                        .eq(ShoppingCart::getSelected, 1)
                        .orderByAsc(ShoppingCart::getId));
        if (carts.isEmpty()) throw new BusinessException("ORDER_CART_EMPTY", "请先选择要结算的商品");

        List<OrderItem> items = new ArrayList<OrderItem>();
        BigDecimal itemAmount = BigDecimal.ZERO;
        for (ShoppingCart cart : carts) {
            DrugSku sku = skuMapper.selectById(cart.getSkuId());
            DrugSpu spu = sku == null ? null : spuMapper.selectById(sku.getSpuId());
            validateCartItem(cart, sku, spu);
            BigDecimal subtotal = sku.getSalePrice().multiply(BigDecimal.valueOf(cart.getQuantity()));
            itemAmount = itemAmount.add(subtotal);
            items.add(OrderItem.builder()
                    .spuId(spu.getId())
                    .skuId(sku.getId())
                    .drugName(firstText(spu.getTradeName(), spu.getGenericName()))
                    .skuSpecification(sku.getSpecification())
                    .approvalNumber(spu.getApprovalNumber())
                    .manufacturer(spu.getManufacturer())
                    .otcType(spu.getOtcType())
                    .unitPrice(sku.getSalePrice())
                    .quantity(cart.getQuantity())
                    .subtotalAmount(subtotal)
                    .build());
        }
        BigDecimal deliveryFee = itemAmount.compareTo(FREE_DELIVERY_THRESHOLD) >= 0
                ? BigDecimal.ZERO : DELIVERY_FEE;
        return new CheckoutContext(
                carts.stream().map(ShoppingCart::getId).collect(Collectors.toList()),
                items,
                itemAmount,
                deliveryFee
        );
    }

    /** 校验购物车商品上下架状态、购买数量限制和实时可售库存。 */
    private void validateCartItem(ShoppingCart cart, DrugSku sku, DrugSpu spu) {
        // 购物车内的展示数据不能作为下单依据，这里始终读取并验证实时 SKU/SPU。
        if (sku == null || !Integer.valueOf(1).equals(sku.getStatus()) || spu == null || !"ON_SALE".equals(spu.getStatus())) {
            throw new BusinessException("ORDER_ITEM_NOT_AVAILABLE", "购物车中存在已下架或停用的药品");
        }
        int min = sku.getMinPurchaseQuantity() == null ? 1 : sku.getMinPurchaseQuantity();
        int max = sku.getMaxPurchaseQuantity() == null ? 99 : sku.getMaxPurchaseQuantity();
        if (cart.getQuantity() < min || cart.getQuantity() > max) {
            throw new BusinessException("ORDER_QUANTITY_INVALID", sku.getSpecification() + "购买数量不符合限制");
        }
        int available = Math.max(value(sku.getStockQuantity()) - value(sku.getLockedQuantity()), 0);
        if (cart.getQuantity() > available) {
            throw new BusinessException("ORDER_STOCK_NOT_ENOUGH", firstText(spu.getTradeName(), spu.getGenericName()) + "库存不足");
        }
    }

    /** 使用行锁读取订单，不存在时抛出统一业务异常。 */
    private Orders requireOrderForUpdate(Long orderId) {
        Orders order = ordersMapper.selectByIdForUpdate(orderId);
        if (order == null) throw orderNotFound();
        return order;
    }

    /** 根据用户和幂等键查找已经创建成功的订单。 */
    private Orders findByIdempotencyKey(Long userId, String idempotencyKey) {
        return ordersMapper.selectOne(new LambdaQueryWrapper<Orders>()
                .eq(Orders::getUserId, userId)
                .eq(Orders::getIdempotencyKey, idempotencyKey));
    }

    /** 断言订单处于指定状态，否则阻止非法状态跳转。 */
    private void requireStatus(Orders order, String status, String message) {
        if (!status.equals(order.getStatus())) throw new BusinessException("ORDER_STATUS_INVALID", message);
    }

    /** 在订单完成后将仍处于配送中的关联骑手恢复为可接单。 */
    private void releaseRider(Long riderId, LocalDateTime now) {
        if (riderId == null) return;
        riderMapper.update(null, new LambdaUpdateWrapper<Rider>()
                .eq(Rider::getId, riderId)
                .eq(Rider::getStatus, RiderConstant.DELIVERING)
                .set(Rider::getStatus, RiderConstant.AVAILABLE)
                .set(Rider::getUpdateTime, now));
    }

    /** 按明细 ID 顺序读取指定订单的全部商品快照。 */
    private List<OrderItem> listItems(Long orderId) {
        return orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId)
                .orderByAsc(OrderItem::getId));
    }

    /** 将订单实体转换为前端展示模型，并装配订单明细。 */
    private OrdersVO toVo(Orders order) {
        OrdersVO vo = new OrdersVO();
        BeanUtils.copyProperties(order, vo);
        vo.setItems(listItems(order.getId()).stream().map(this::toItemVo).collect(Collectors.toList()));
        return vo;
    }

    /** 将订单明细实体转换为前端展示模型。 */
    private OrderItemVO toItemVo(OrderItem item) {
        OrderItemVO vo = new OrderItemVO();
        BeanUtils.copyProperties(item, vo);
        return vo;
    }

    /** 将 MyBatis-Plus 分页结果转换为项目统一的分页 VO。 */
    private PageVO<OrdersVO> pageVo(IPage<Orders> page) {
        List<OrdersVO> records = page.getRecords().stream().map(this::toVo).collect(Collectors.toList());
        return PageVO.<OrdersVO>builder()
                .current(page.getCurrent()).size(page.getSize()).total(page.getTotal()).pages(page.getPages())
                .records(records).build();
    }

    /** 将地址中的省、市、区和详细地址安全拼接为订单地址快照。 */
    private String fullAddress(UserAddress address) {
        List<String> parts = new ArrayList<String>();
        addAddressPart(parts, address.getProvinceName());
        addAddressPart(parts, address.getCityName());
        addAddressPart(parts, address.getDistrictName());
        addAddressPart(parts, address.getDetail());
        return String.join(" ", parts);
    }

    /** 将非空地址片段去除首尾空格后加入拼接列表。 */
    private void addAddressPart(List<String> parts, String value) {
        if (StringUtils.hasText(value)) parts.add(value.trim());
    }

    /** 使用时间戳和随机片段生成便于展示且低碰撞的订单号。 */
    private String generateOrderNo() {
        return "ZYSD" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
    }

    /** 将非法页码修正为第一页。 */
    private long safePage(long current) {
        return current < 1 ? 1 : current;
    }

    /** 将分页大小限制在 1 到 50 条之间，并为非法值提供默认值。 */
    private long safeSize(long size) {
        return size < 1 ? 10 : Math.min(size, 50);
    }

    /** 将可能为空的库存数字转换为可安全计算的整数。 */
    private int value(Integer number) {
        return number == null ? 0 : number;
    }

    /** 优先返回首选文本，为空时回退到备用文本。 */
    private String firstText(String preferred, String fallback) {
        return StringUtils.hasText(preferred) ? preferred : fallback;
    }

    /** 去除可选文本两端空格，并将空白文本规范化为 null。 */
    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    /** 创建统一的“订单不存在或无权访问”业务异常。 */
    private BusinessException orderNotFound() {
        return new BusinessException("ORDER_NOT_FOUND", "订单不存在或无权访问");
    }

    /** 一次结算校验的内部计算结果，只在 Service 事务中流转。 */
    private static class CheckoutContext {
        private final List<Long> cartIds;
        private final List<OrderItem> items;
        private final BigDecimal itemAmount;
        private final BigDecimal deliveryFee;

        /** 保存一次结算产生的购物车 ID、明细快照和金额计算结果。 */
        private CheckoutContext(List<Long> cartIds, List<OrderItem> items, BigDecimal itemAmount, BigDecimal deliveryFee) {
            this.cartIds = cartIds;
            this.items = items;
            this.itemAmount = itemAmount;
            this.deliveryFee = deliveryFee;
        }
    }
}

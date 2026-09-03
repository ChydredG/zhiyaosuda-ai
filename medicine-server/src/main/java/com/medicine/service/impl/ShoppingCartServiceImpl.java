package com.medicine.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.common.exception.BusinessException;
import com.medicine.mapper.DrugImageMapper;
import com.medicine.mapper.DrugSkuMapper;
import com.medicine.mapper.DrugSpuMapper;
import com.medicine.mapper.ShoppingCartMapper;
import com.medicine.pojo.entity.DrugImage;
import com.medicine.pojo.entity.DrugSku;
import com.medicine.pojo.entity.DrugSpu;
import com.medicine.pojo.entity.ShoppingCart;
import com.medicine.pojo.vo.CartItemVO;
import com.medicine.pojo.vo.CartVO;
import com.medicine.service.ShoppingCartService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ShoppingCartServiceImpl extends ServiceImpl<ShoppingCartMapper, ShoppingCart> implements ShoppingCartService {

    private final ShoppingCartMapper cartMapper;
    private final DrugSkuMapper skuMapper;
    private final DrugSpuMapper spuMapper;
    private final DrugImageMapper imageMapper;

    public ShoppingCartServiceImpl(ShoppingCartMapper cartMapper,
                                   DrugSkuMapper skuMapper,
                                   DrugSpuMapper spuMapper,
                                   DrugImageMapper imageMapper) {
        this.cartMapper = cartMapper;
        this.skuMapper = skuMapper;
        this.spuMapper = spuMapper;
        this.imageMapper = imageMapper;
    }

    @Override
    public CartVO getCart(Long userId) {
        return assembleCart(userId);
    }

    @Override
    @Transactional
    public CartVO add(Long userId, Long skuId, Integer quantity) {
        ShoppingCart existing = cartMapper.selectByUserAndSkuForUpdate(userId, skuId);
        int mergedQuantity = quantity + (existing == null ? 0 : existing.getQuantity());
        validateSaleable(skuId, mergedQuantity);
        if (existing == null) {
            cartMapper.insert(ShoppingCart.builder()
                    .userId(userId)
                    .skuId(skuId)
                    .quantity(quantity)
                    .selected(1)
                    .source("MANUAL")
                    .build());
        } else {
            cartMapper.update(null, new LambdaUpdateWrapper<ShoppingCart>()
                    .set(ShoppingCart::getQuantity, mergedQuantity)
                    .set(ShoppingCart::getSelected, 1)
                    .eq(ShoppingCart::getId, existing.getId())
                    .eq(ShoppingCart::getUserId, userId));
        }
        return assembleCart(userId);
    }

    @Override
    @Transactional
    public CartVO updateQuantity(Long userId, Long cartId, Integer quantity) {
        ShoppingCart cart = requireOwnedCart(userId, cartId);
        validateSaleable(cart.getSkuId(), quantity);
        cartMapper.update(null, new LambdaUpdateWrapper<ShoppingCart>()
                .set(ShoppingCart::getQuantity, quantity)
                .eq(ShoppingCart::getId, cartId)
                .eq(ShoppingCart::getUserId, userId));
        return assembleCart(userId);
    }

    @Override
    @Transactional
    public CartVO updateSelected(Long userId, Long cartId, boolean selected) {
        ShoppingCart cart = requireOwnedCart(userId, cartId);
        if (selected) validateSaleable(cart.getSkuId(), cart.getQuantity());
        cartMapper.update(null, new LambdaUpdateWrapper<ShoppingCart>()
                .set(ShoppingCart::getSelected, selected ? 1 : 0)
                .eq(ShoppingCart::getId, cartId)
                .eq(ShoppingCart::getUserId, userId));
        return assembleCart(userId);
    }

    @Override
    @Transactional
    public CartVO delete(Long userId, Long cartId) {
        requireOwnedCart(userId, cartId);
        cartMapper.delete(new LambdaQueryWrapper<ShoppingCart>()
                .eq(ShoppingCart::getId, cartId)
                .eq(ShoppingCart::getUserId, userId));
        return assembleCart(userId);
    }

    @Override
    @Transactional
    public CartVO clearInvalid(Long userId) {
        CartVO cart = assembleCart(userId);
        List<Long> invalidIds = cart.getItems().stream()
                .filter(item -> !Boolean.TRUE.equals(item.getValid()))
                .map(CartItemVO::getId)
                .collect(Collectors.toList());
        if (!invalidIds.isEmpty()) {
            cartMapper.delete(new LambdaQueryWrapper<ShoppingCart>()
                    .eq(ShoppingCart::getUserId, userId)
                    .in(ShoppingCart::getId, invalidIds));
        }
        return assembleCart(userId);
    }

    private CartVO assembleCart(Long userId) {
        List<ShoppingCart> carts = cartMapper.selectList(new LambdaQueryWrapper<ShoppingCart>()
                .eq(ShoppingCart::getUserId, userId)
                .orderByDesc(ShoppingCart::getUpdateTime)
                .orderByDesc(ShoppingCart::getId));
        if (carts.isEmpty()) return emptyCart();

        List<Long> skuIds = carts.stream().map(ShoppingCart::getSkuId).distinct().collect(Collectors.toList());
        Map<Long, DrugSku> skuMap = skuMapper.selectByIds(skuIds).stream()
                .collect(Collectors.toMap(DrugSku::getId, Function.identity()));
        List<Long> spuIds = skuMap.values().stream().map(DrugSku::getSpuId).distinct().collect(Collectors.toList());
        Map<Long, DrugSpu> spuMap = spuIds.isEmpty() ? Collections.emptyMap()
                : spuMapper.selectByIds(spuIds).stream()
                .collect(Collectors.toMap(DrugSpu::getId, Function.identity()));
        Map<Long, DrugImage> coverMap = loadCoverMap(spuIds);

        List<CartItemVO> items = new ArrayList<CartItemVO>();
        for (ShoppingCart cart : carts) {
            DrugSku sku = skuMap.get(cart.getSkuId());
            DrugSpu spu = sku == null ? null : spuMap.get(sku.getSpuId());
            items.add(toItemVo(cart, sku, spu, spu == null ? null : coverMap.get(spu.getId())));
        }
        int itemCount = items.stream().mapToInt(CartItemVO::getQuantity).sum();
        int selectedCount = items.stream()
                .filter(item -> Boolean.TRUE.equals(item.getSelected()) && Boolean.TRUE.equals(item.getValid()))
                .mapToInt(CartItemVO::getQuantity).sum();
        BigDecimal selectedAmount = items.stream()
                .filter(item -> Boolean.TRUE.equals(item.getSelected()) && Boolean.TRUE.equals(item.getValid()))
                .map(item -> item.getSalePrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return CartVO.builder()
                .items(items)
                .itemCount(itemCount)
                .selectedCount(selectedCount)
                .selectedAmount(selectedAmount)
                .build();
    }

    private CartItemVO toItemVo(ShoppingCart cart, DrugSku sku, DrugSpu spu, DrugImage cover) {
        int availableStock = sku == null ? 0 : availableStock(sku);
        String invalidReason = invalidReason(cart, sku, spu, availableStock);
        return CartItemVO.builder()
                .id(cart.getId())
                .spuId(spu == null ? null : spu.getId())
                .skuId(cart.getSkuId())
                .drugName(spu == null ? "药品已失效" : firstText(spu.getTradeName(), spu.getGenericName()))
                .genericName(spu == null ? null : spu.getGenericName())
                .specification(sku == null ? "规格已失效" : sku.getSpecification())
                .packageUnit(sku == null ? null : sku.getPackageUnit())
                .salePrice(sku == null || sku.getSalePrice() == null ? BigDecimal.ZERO : sku.getSalePrice())
                .marketPrice(sku == null ? null : sku.getMarketPrice())
                .quantity(cart.getQuantity())
                .selected(Integer.valueOf(1).equals(cart.getSelected()))
                .availableStock(availableStock)
                .minPurchaseQuantity(sku == null ? 1 : defaultInt(sku.getMinPurchaseQuantity(), 1))
                .maxPurchaseQuantity(sku == null ? 1 : defaultInt(sku.getMaxPurchaseQuantity(), 99))
                .valid(invalidReason == null)
                .invalidReason(invalidReason)
                .coverImageUrl(cover == null ? null : "/api/user/catalog/images/" + cover.getId() + "/content")
                .source(cart.getSource())
                .build();
    }

    private String invalidReason(ShoppingCart cart, DrugSku sku, DrugSpu spu, int availableStock) {
        if (sku == null) return "药品规格已删除";
        if (!Integer.valueOf(1).equals(sku.getStatus())) return "药品规格已停用";
        if (spu == null || !"ON_SALE".equals(spu.getStatus())) return "药品已下架";
        if (availableStock <= 0) return "药品暂时缺货";
        if (cart.getQuantity() > availableStock) return "库存不足，当前仅剩 " + availableStock + " 件";
        int min = defaultInt(sku.getMinPurchaseQuantity(), 1);
        int max = defaultInt(sku.getMaxPurchaseQuantity(), 99);
        if (cart.getQuantity() < min || cart.getQuantity() > max) return "购买数量应在 " + min + " 至 " + max + " 件之间";
        return null;
    }

    private void validateSaleable(Long skuId, int quantity) {
        DrugSku sku = skuMapper.selectById(skuId);
        if (sku == null || !Integer.valueOf(1).equals(sku.getStatus())) {
            throw new BusinessException("CART_SKU_NOT_AVAILABLE", "药品规格不存在或已停用");
        }
        DrugSpu spu = spuMapper.selectById(sku.getSpuId());
        if (spu == null || !"ON_SALE".equals(spu.getStatus())) {
            throw new BusinessException("CART_DRUG_NOT_AVAILABLE", "药品不存在或已下架");
        }
        int min = defaultInt(sku.getMinPurchaseQuantity(), 1);
        int max = defaultInt(sku.getMaxPurchaseQuantity(), 99);
        if (quantity < min || quantity > max) {
            throw new BusinessException("CART_QUANTITY_INVALID", "购买数量应在 " + min + " 至 " + max + " 件之间");
        }
        int available = availableStock(sku);
        if (quantity > available) {
            throw new BusinessException("CART_STOCK_NOT_ENOUGH", available <= 0 ? "药品暂时缺货" : "库存不足，当前仅剩 " + available + " 件");
        }
        return;
    }

    private ShoppingCart requireOwnedCart(Long userId, Long cartId) {
        ShoppingCart cart = cartMapper.selectOwnedByIdForUpdate(userId, cartId);
        if (cart == null) {
            throw new BusinessException("CART_ITEM_NOT_FOUND", "购物车商品不存在或无权操作");
        }
        return cart;
    }

    private Map<Long, DrugImage> loadCoverMap(List<Long> spuIds) {
        if (spuIds.isEmpty()) return Collections.emptyMap();
        List<DrugImage> images = imageMapper.selectList(new LambdaQueryWrapper<DrugImage>()
                .in(DrugImage::getSpuId, spuIds));
        images.sort(Comparator.comparingInt(this::imagePriority)
                .thenComparing(DrugImage::getSort)
                .thenComparing(DrugImage::getId));
        Map<Long, DrugImage> result = new LinkedHashMap<Long, DrugImage>();
        images.forEach(image -> result.putIfAbsent(image.getSpuId(), image));
        return result;
    }

    private int imagePriority(DrugImage image) {
        if (image.getSkuId() == null && "MAIN".equals(image.getImageType())) return 0;
        if (image.getSkuId() == null) return 1;
        if ("MAIN".equals(image.getImageType())) return 2;
        return 3;
    }

    private int availableStock(DrugSku sku) {
        return Math.max(defaultInt(sku.getStockQuantity(), 0) - defaultInt(sku.getLockedQuantity(), 0), 0);
    }

    private int defaultInt(Integer value, int defaultValue) {
        return value == null ? defaultValue : value;
    }

    private String firstText(String preferred, String fallback) {
        return preferred == null || preferred.trim().isEmpty() ? fallback : preferred;
    }

    private CartVO emptyCart() {
        return CartVO.builder()
                .items(Collections.emptyList())
                .itemCount(0)
                .selectedCount(0)
                .selectedAmount(BigDecimal.ZERO)
                .build();
    }

}

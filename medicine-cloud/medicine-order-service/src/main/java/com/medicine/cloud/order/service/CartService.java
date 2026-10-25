package com.medicine.cloud.order.service;

import com.medicine.cloud.common.exception.BusinessException;
import com.medicine.cloud.contract.catalog.SkuSnapshot;
import com.medicine.cloud.contract.inventory.InventoryAvailability;
import com.medicine.cloud.order.client.CatalogClient;
import com.medicine.cloud.order.client.InventoryClient;
import com.medicine.cloud.order.entity.ShoppingCartEntity;
import com.medicine.cloud.order.mapper.ShoppingCartMapper;
import com.medicine.cloud.order.vo.CartItemView;
import com.medicine.cloud.order.vo.CartView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class CartService {
    private final ShoppingCartMapper cartMapper;
    private final CatalogClient catalogClient;
    private final InventoryClient inventoryClient;

    public CartService(ShoppingCartMapper cartMapper, CatalogClient catalogClient,
                       InventoryClient inventoryClient) {
        this.cartMapper = cartMapper;
        this.catalogClient = catalogClient;
        this.inventoryClient = inventoryClient;
    }

    public CartView cart(Long userId) {
        List<CartItemView> items = new ArrayList<CartItemView>();
        BigDecimal selectedAmount = BigDecimal.ZERO;
        int selectedCount = 0;
        for (ShoppingCartEntity entity : cartMapper.selectByUserId(userId)) {
            CartItemView item = basicView(entity);
            int quantity = entity.getQuantity();
            try {
                SkuSnapshot sku = catalogClient.sku(entity.getSkuId());
                InventoryAvailability stock = inventoryClient.availability(sku.getSkuId());
                boolean valid = sku.isSaleable() && stock.getAvailableQuantity() >= quantity
                        && quantity >= sku.getMinPurchaseQuantity() && quantity <= sku.getMaxPurchaseQuantity();
                fillSku(item, sku, stock, valid);
                if (valid && Integer.valueOf(1).equals(entity.getSelected())) {
                    selectedCount += quantity;
                    selectedAmount = selectedAmount.add(item.getSubtotal());
                }
            } catch (Exception exception) {
                item.setValid(false);
                item.setInvalidReason("商品或库存服务暂不可用");
            }
            items.add(item);
        }
        CartView result = new CartView();
        result.setItems(items);
        result.setSelectedCount(selectedCount);
        result.setSelectedAmount(selectedAmount);
        return result;
    }

    @Transactional
    public CartView add(Long userId, Long skuId, int quantity) {
        validateSku(skuId, quantity);
        ShoppingCartEntity existing = cartMapper.selectForUpdate(userId, skuId);
        if (existing == null) {
            ShoppingCartEntity cart = new ShoppingCartEntity();
            cart.setUserId(userId);
            cart.setSkuId(skuId);
            cart.setQuantity(quantity);
            cart.setSelected(1);
            cartMapper.insert(cart);
        } else {
            int merged = existing.getQuantity() + quantity;
            validateSku(skuId, merged);
            cartMapper.mergeQuantity(existing.getId(), merged);
        }
        return cart(userId);
    }

    public CartView quantity(Long userId, Long cartId, int quantity) {
        ShoppingCartEntity cart = owned(userId, cartId);
        validateSku(cart.getSkuId(), quantity);
        cartMapper.updateQuantity(userId, cartId, quantity);
        return cart(userId);
    }

    public CartView selected(Long userId, Long cartId, boolean selected) {
        owned(userId, cartId);
        cartMapper.updateSelected(userId, cartId, selected ? 1 : 0);
        return cart(userId);
    }

    public CartView delete(Long userId, Long cartId) {
        cartMapper.deleteOwned(userId, cartId);
        return cart(userId);
    }

    @Transactional
    public CartView clearInvalid(Long userId) {
        for (ShoppingCartEntity row : cartMapper.selectByUserId(userId)) {
            try {
                SkuSnapshot sku = catalogClient.sku(row.getSkuId());
                InventoryAvailability stock = inventoryClient.availability(row.getSkuId());
                boolean valid = sku.isSaleable() && row.getQuantity() >= sku.getMinPurchaseQuantity()
                        && row.getQuantity() <= sku.getMaxPurchaseQuantity()
                        && stock.getAvailableQuantity() >= row.getQuantity();
                if (valid) continue;
            } catch (Exception ignored) {
                // A missing/downstream-invalid SKU is invalid from the user's perspective.
            }
            cartMapper.deleteOwned(userId, row.getId());
        }
        return cart(userId);
    }

    private void validateSku(Long skuId, int quantity) {
        SkuSnapshot sku = catalogClient.sku(skuId);
        InventoryAvailability stock = inventoryClient.availability(skuId);
        if (!sku.isSaleable()) throw new BusinessException("SKU_NOT_SALEABLE", "商品已下架");
        if (quantity < sku.getMinPurchaseQuantity() || quantity > sku.getMaxPurchaseQuantity()) {
            throw new BusinessException("QUANTITY_INVALID", "购买数量超出范围");
        }
        if (stock.getAvailableQuantity() < quantity) {
            throw new BusinessException("INVENTORY_NOT_ENOUGH", "库存不足");
        }
    }

    private ShoppingCartEntity owned(Long userId, Long cartId) {
        ShoppingCartEntity cart = cartMapper.selectOwned(userId, cartId);
        if (cart == null) throw new BusinessException("CART_NOT_FOUND", "购物车项不存在");
        return cart;
    }

    private CartItemView basicView(ShoppingCartEntity entity) {
        CartItemView view = new CartItemView();
        view.setId(entity.getId());
        view.setSkuId(entity.getSkuId());
        view.setQuantity(entity.getQuantity());
        view.setSelected(entity.getSelected());
        view.setCreateTime(entity.getCreateTime());
        view.setUpdateTime(entity.getUpdateTime());
        return view;
    }

    private void fillSku(CartItemView item, SkuSnapshot sku, InventoryAvailability stock, boolean valid) {
        item.setSpuId(sku.getSpuId());
        item.setDrugName(sku.getDrugName());
        item.setGenericName(sku.getGenericName());
        item.setSpecification(sku.getSpecification());
        item.setPackageUnit(sku.getPackageUnit());
        item.setCoverImageUrl(sku.getCoverImageUrl());
        item.setSalePrice(sku.getSalePrice());
        item.setMinPurchaseQuantity(sku.getMinPurchaseQuantity());
        item.setMaxPurchaseQuantity(sku.getMaxPurchaseQuantity());
        item.setAvailableStock(stock.getAvailableQuantity());
        item.setValid(valid);
        item.setSubtotal(sku.getSalePrice().multiply(BigDecimal.valueOf(item.getQuantity())));
    }
}

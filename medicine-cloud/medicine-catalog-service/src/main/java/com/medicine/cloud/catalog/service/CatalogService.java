package com.medicine.cloud.catalog.service;

import com.medicine.cloud.catalog.client.InventoryClient;
import com.medicine.cloud.catalog.entity.DrugCategoryEntity;
import com.medicine.cloud.catalog.entity.DrugImageEntity;
import com.medicine.cloud.catalog.entity.DrugSkuEntity;
import com.medicine.cloud.catalog.entity.DrugSpuEntity;
import com.medicine.cloud.catalog.mapper.DrugCategoryMapper;
import com.medicine.cloud.catalog.mapper.DrugImageMapper;
import com.medicine.cloud.catalog.mapper.DrugSkuMapper;
import com.medicine.cloud.catalog.mapper.DrugSpuMapper;
import com.medicine.cloud.catalog.vo.CatalogStatsView;
import com.medicine.cloud.catalog.vo.CategoryView;
import com.medicine.cloud.catalog.vo.DrugDetailView;
import com.medicine.cloud.catalog.vo.DrugImageView;
import com.medicine.cloud.catalog.vo.DrugSkuView;
import com.medicine.cloud.catalog.vo.DrugSpuView;
import com.medicine.cloud.catalog.vo.SkuSnapshotProjection;
import com.medicine.cloud.common.api.PageResult;
import com.medicine.cloud.common.exception.BusinessException;
import com.medicine.cloud.contract.catalog.SkuSnapshot;
import com.medicine.cloud.contract.catalog.AiCandidateBatch;
import com.medicine.cloud.contract.catalog.AiCandidateBatch.Check;
import com.medicine.cloud.contract.catalog.AiCandidateBatch.Status;
import com.medicine.cloud.contract.inventory.InventoryAvailability;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class CatalogService {
    private final DrugCategoryMapper categoryMapper;
    private final DrugSpuMapper spuMapper;
    private final DrugSkuMapper skuMapper;
    private final DrugImageMapper imageMapper;
    private final InventoryClient inventoryClient;

    public CatalogService(DrugCategoryMapper categoryMapper, DrugSpuMapper spuMapper,
                          DrugSkuMapper skuMapper, DrugImageMapper imageMapper,
                          InventoryClient inventoryClient) {
        this.categoryMapper = categoryMapper;
        this.spuMapper = spuMapper;
        this.skuMapper = skuMapper;
        this.imageMapper = imageMapper;
        this.inventoryClient = inventoryClient;
    }

    public List<CategoryView> categories() {
        List<CategoryView> result = new ArrayList<CategoryView>();
        for (DrugCategoryEntity entity : categoryMapper.selectEnabled()) result.add(toView(entity));
        return result;
    }

    public List<DrugSpuView> search(String keyword, int limit) {
        return searchPage(keyword, null, "default", 1, limit).getRecords();
    }

    public PageResult<DrugSpuView> searchPage(String keyword, Long categoryId, String sort,
                                              int current, int size) {
        String filter = keyword == null ? "" : keyword.trim();
        int pageSize = Math.min(Math.max(size, 1), 100);
        int pageCurrent = Math.max(current, 1);
        List<DrugSpuView> records = new ArrayList<DrugSpuView>();
        for (DrugSpuEntity entity : spuMapper.selectSearchPage(filter, categoryId, sort,
                (pageCurrent - 1) * pageSize, pageSize)) {
            DrugSpuView view = toView(entity);
            enrichCatalog(view);
            records.add(view);
        }
        return new PageResult<DrugSpuView>(pageCurrent, pageSize,
                spuMapper.countSearch(filter, categoryId), records);
    }

    public DrugDetailView detail(Long spuId) {
        DrugSpuEntity entity = spuMapper.selectOnSaleById(spuId);
        if (entity == null) throw new BusinessException("DRUG_NOT_FOUND", "药品不存在或已下架");
        List<DrugSkuView> skus = saleableSkus(spuId);
        List<DrugImageView> images = imageMetadata(spuId);
        List<CategoryView> categories = new ArrayList<CategoryView>();
        for (DrugCategoryEntity category : categoryMapper.selectEnabledBySpuId(spuId)) {
            categories.add(toView(category));
        }
        DrugDetailView result = new DrugDetailView();
        result.setSpu(toView(entity));
        result.setSkus(skus);
        result.setImages(images);
        result.setCategories(categories);
        return result;
    }

    public SkuSnapshot sku(Long skuId) {
        SkuSnapshotProjection row = skuMapper.selectSnapshot(skuId);
        if (row == null) throw new BusinessException("SKU_NOT_FOUND", "SKU 不存在");
        SkuSnapshot result = new SkuSnapshot();
        result.setSkuId(row.getSkuId());
        result.setSpuId(row.getSpuId());
        result.setSkuCode(row.getSkuCode());
        result.setGenericName(row.getGenericName());
        result.setSpecification(row.getSpecification());
        result.setPackageUnit(row.getPackageUnit());
        result.setSalePrice(row.getSalePrice());
        result.setMinPurchaseQuantity(row.getMinPurchaseQuantity());
        result.setMaxPurchaseQuantity(row.getMaxPurchaseQuantity());
        result.setDrugName(row.getTradeName() == null || row.getTradeName().trim().isEmpty()
                ? row.getGenericName() : row.getTradeName());
        result.setCoverImageUrl(row.getImageId() == null ? null
                : "/api/user/catalog/images/" + row.getImageId() + "/content");
        result.setSaleable(Integer.valueOf(1).equals(row.getStatus())
                && "ON_SALE".equals(row.getSpuStatus()));
        return result;
    }

    public List<SkuSnapshot> skus(List<Long> skuIds) {
        List<SkuSnapshot> result = new ArrayList<SkuSnapshot>();
        if (skuIds == null) return result;
        int count = 0;
        for (Long skuId : skuIds) {
            if (skuId == null || count >= 100) continue;
            try {
                result.add(sku(skuId));
                count++;
            } catch (BusinessException ignored) {
                // Historical inventory rows may outlive a catalog record.
            }
        }
        return result;
    }

    public List<DrugSpuView> aiSearch(String keyword, int limit) {
        List<DrugSpuView> result = new ArrayList<DrugSpuView>();
        for (DrugSpuEntity row : spuMapper.selectOtc(keyword.trim(), Math.max(1, Math.min(limit, 10)))) {
            DrugSpuView view = toView(row);
            enrichCatalog(view);
            result.add(view);
        }
        return result;
    }

    public static boolean isOtc(String value) {
        return "OTC_A".equals(value) || "OTC_B".equals(value);
    }

    /** 只读取指定规格的库存。不可售、无库存、库存服务不可用分别返回。 */
    public Check verifyCandidate(AiCandidateBatch.Item item) {
        DrugSpuEntity spu = spuMapper.selectOnSaleById(item.spuId);
        if (spu == null || !isOtc(spu.getOtcType()) || !"ON_SALE".equals(spu.getStatus())) {
            return new Check(item, Status.NOT_ELIGIBLE);
        }
        DrugSkuEntity sku = skuMapper.selectActiveById(item.skuId);
        if (sku == null || !item.spuId.equals(sku.getSpuId()) || !Integer.valueOf(1).equals(sku.getStatus())) {
            return new Check(item, Status.NOT_ELIGIBLE);
        }
        DrugSkuView view = toView(sku);
        enrichInventory(view);
        if (Boolean.TRUE.equals(view.getInventoryUnavailable())) {
            return new Check(item, Status.INVENTORY_UNAVAILABLE);
        }
        int minimum = Math.max(1, view.getMinPurchaseQuantity() == null ? 1 : view.getMinPurchaseQuantity());
        if (view.getAvailableStock() < minimum) return new Check(item, Status.OUT_OF_STOCK);
        Check check = new Check(item, Status.OK);
        check.name = spu.getGenericName();
        check.specification = view.getSpecification();
        return check;
    }

    public CatalogStatsView stats() {
        CatalogStatsView result = new CatalogStatsView();
        result.setOnSaleDrugCount(spuMapper.countOnSale());
        result.setActiveSkuCount(skuMapper.countActive());
        return result;
    }

    private void enrichCatalog(DrugSpuView view) {
        List<DrugSkuView> skus = saleableSkus(view.getId());
        List<DrugImageView> images = imageMetadata(view.getId());
        DrugSkuView preferred = preferredSku(skus);
        view.setSkus(skus);
        view.setImages(images);
        view.setPreferredSku(preferred);
        view.setInStock(preferred != null && Boolean.TRUE.equals(preferred.getInStock()));
        view.setCoverImageUrl(coverImage(images));
    }

    private List<DrugSkuView> saleableSkus(Long spuId) {
        List<DrugSkuView> result = new ArrayList<DrugSkuView>();
        for (DrugSkuEntity entity : skuMapper.selectSaleableBySpuId(spuId)) {
            DrugSkuView view = toView(entity);
            enrichInventory(view);
            result.add(view);
        }
        return result;
    }

    private List<DrugImageView> imageMetadata(Long spuId) {
        List<DrugImageView> result = new ArrayList<DrugImageView>();
        for (DrugImageEntity entity : imageMapper.selectMetadataBySpuId(spuId)) {
            result.add(toView(entity, false));
        }
        return result;
    }

    private void enrichInventory(DrugSkuView sku) {
        try {
            InventoryAvailability availability = inventoryClient.availability(sku.getId());
            if (!sku.getId().equals(availability.getSkuId())) {
                throw new IllegalStateException("库存响应与所查规格不匹配");
            }
            sku.setStockQuantity(availability.getStockQuantity());
            sku.setLockedQuantity(availability.getLockedQuantity());
            sku.setWarningThreshold(availability.getWarningThreshold());
            sku.setAvailableStock(availability.getAvailableQuantity());
            sku.setInStock(availability.getAvailableQuantity() > 0);
        } catch (Exception exception) {
            sku.setStockQuantity(0);
            sku.setLockedQuantity(0);
            sku.setWarningThreshold(0);
            sku.setAvailableStock(0);
            sku.setInStock(false);
            sku.setInventoryUnavailable(true);
        }
    }

    private DrugSkuView preferredSku(List<DrugSkuView> skus) {
        for (DrugSkuView sku : skus) if (Boolean.TRUE.equals(sku.getInStock())) return sku;
        return skus.isEmpty() ? null : skus.get(0);
    }

    private String coverImage(List<DrugImageView> images) {
        for (DrugImageView image : images) {
            if ("MAIN".equals(image.getImageType()) && image.getSkuId() == null) return image.getContentUrl();
        }
        return images.isEmpty() ? null : images.get(0).getContentUrl();
    }

    CategoryView toView(DrugCategoryEntity entity) {
        CategoryView view = new CategoryView();
        BeanUtils.copyProperties(entity, view);
        return view;
    }

    DrugSpuView toView(DrugSpuEntity entity) {
        DrugSpuView view = new DrugSpuView();
        BeanUtils.copyProperties(entity, view);
        return view;
    }

    DrugSkuView toView(DrugSkuEntity entity) {
        DrugSkuView view = new DrugSkuView();
        BeanUtils.copyProperties(entity, view);
        return view;
    }

    DrugImageView toView(DrugImageEntity entity, boolean admin) {
        DrugImageView view = new DrugImageView();
        BeanUtils.copyProperties(entity, view);
        view.setContentUrl((admin ? "/api/admin/drug-images/" : "/api/user/catalog/images/")
                + entity.getId() + "/content");
        return view;
    }
}

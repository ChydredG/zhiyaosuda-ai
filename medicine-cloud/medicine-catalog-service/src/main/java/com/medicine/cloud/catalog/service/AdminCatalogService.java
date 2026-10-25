package com.medicine.cloud.catalog.service;

import com.medicine.cloud.catalog.client.InventoryClient;
import com.medicine.cloud.catalog.entity.DrugCategoryEntity;
import com.medicine.cloud.catalog.entity.DrugCategoryRelationEntity;
import com.medicine.cloud.catalog.entity.DrugImageEntity;
import com.medicine.cloud.catalog.entity.DrugSkuEntity;
import com.medicine.cloud.catalog.entity.DrugSpuEntity;
import com.medicine.cloud.catalog.mapper.DrugCategoryMapper;
import com.medicine.cloud.catalog.mapper.DrugCategoryRelationMapper;
import com.medicine.cloud.catalog.mapper.DrugImageMapper;
import com.medicine.cloud.catalog.mapper.DrugSkuMapper;
import com.medicine.cloud.catalog.mapper.DrugSpuMapper;
import com.medicine.cloud.catalog.vo.CategoryView;
import com.medicine.cloud.catalog.vo.DrugCategoryRelationView;
import com.medicine.cloud.catalog.vo.DrugImageView;
import com.medicine.cloud.catalog.vo.DrugSkuView;
import com.medicine.cloud.catalog.vo.DrugSpuView;
import com.medicine.cloud.common.api.PageResult;
import com.medicine.cloud.common.exception.BusinessException;
import com.medicine.cloud.contract.inventory.InventoryAvailability;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class AdminCatalogService {
    private final DrugCategoryMapper categoryMapper;
    private final DrugSpuMapper spuMapper;
    private final DrugSkuMapper skuMapper;
    private final DrugCategoryRelationMapper relationMapper;
    private final DrugImageMapper imageMapper;
    private final InventoryClient inventoryClient;
    private final CatalogService catalogService;

    public AdminCatalogService(DrugCategoryMapper categoryMapper, DrugSpuMapper spuMapper,
                               DrugSkuMapper skuMapper, DrugCategoryRelationMapper relationMapper,
                               DrugImageMapper imageMapper, InventoryClient inventoryClient,
                               CatalogService catalogService) {
        this.categoryMapper = categoryMapper;
        this.spuMapper = spuMapper;
        this.skuMapper = skuMapper;
        this.relationMapper = relationMapper;
        this.imageMapper = imageMapper;
        this.inventoryClient = inventoryClient;
        this.catalogService = catalogService;
    }

    public PageResult<CategoryView> categoryPage(int current, int size) {
        int pageCurrent = pageCurrent(current);
        int pageSize = pageSize(size);
        List<CategoryView> records = new ArrayList<CategoryView>();
        for (DrugCategoryEntity entity : categoryMapper.selectAdminPage(
                offset(pageCurrent, pageSize), pageSize)) records.add(catalogService.toView(entity));
        return new PageResult<CategoryView>(pageCurrent, pageSize, categoryMapper.countAdmin(), records);
    }

    public CategoryView category(Long id) {
        return catalogService.toView(categoryEntity(id));
    }

    public CategoryView createCategory(Map<String, Object> command) {
        Long parentId = longValue(command.get("parentId"), 0L);
        int status = intValue(command.get("status"), 1);
        validateParent(null, parentId, status);
        DrugCategoryEntity category = new DrugCategoryEntity();
        category.setParentId(parentId);
        category.setName(string(command.get("name")));
        category.setCode(string(command.get("code")));
        category.setIconUrl(string(command.get("iconUrl")));
        category.setDescription(string(command.get("description")));
        category.setSort(intValue(command.get("sort"), 0));
        category.setStatus(status);
        categoryMapper.insert(category);
        return category(category.getId());
    }

    @Transactional
    public CategoryView updateCategory(Long id, Map<String, Object> command) {
        DrugCategoryEntity category = categoryEntity(id);
        Long parentId = longValue(command.get("parentId"), 0L);
        int status = intValue(command.get("status"), 1);
        validateParent(id, parentId, status);
        category.setParentId(parentId);
        category.setName(string(command.get("name")));
        category.setCode(string(command.get("code")));
        category.setIconUrl(string(command.get("iconUrl")));
        category.setDescription(string(command.get("description")));
        category.setSort(intValue(command.get("sort"), 0));
        category.setStatus(status);
        categoryMapper.updateById(category);
        if (status == 0) disableChildren(id);
        return category(id);
    }

    public void deleteCategory(Long id) {
        if (categoryMapper.countChildren(id) > 0 || relationMapper.countByCategoryId(id) > 0) {
            throw new BusinessException("CATEGORY_IN_USE", "分类存在子分类或关联药品，不能删除");
        }
        if (categoryMapper.softDelete(id) != 1) {
            throw new BusinessException("RESOURCE_NOT_FOUND", "分类不存在");
        }
    }

    public PageResult<DrugSpuView> spuPage(int current, int size) {
        int pageCurrent = pageCurrent(current);
        int pageSize = pageSize(size);
        List<DrugSpuView> records = new ArrayList<DrugSpuView>();
        for (DrugSpuEntity entity : spuMapper.selectAdminPage(offset(pageCurrent, pageSize), pageSize)) {
            records.add(catalogService.toView(entity));
        }
        return new PageResult<DrugSpuView>(pageCurrent, pageSize, spuMapper.countAdmin(), records);
    }

    public DrugSpuView spu(Long id) {
        DrugSpuView view = catalogService.toView(spuEntity(id));
        view.setCategoryIds(relationMapper.selectCategoryIds(id));
        List<DrugSkuView> skus = new ArrayList<DrugSkuView>();
        for (DrugSkuEntity entity : skuMapper.selectAdminBySpuId(id)) skus.add(adminSkuView(entity));
        view.setSkus(skus);
        return view;
    }

    @Transactional
    public DrugSpuView createSpu(Map<String, Object> command) {
        List<Long> categories = categoryIds(command);
        if (categories.isEmpty()) throw new BusinessException("CATEGORY_REQUIRED", "药品至少关联一个分类");
        DrugSpuEntity spu = new DrugSpuEntity();
        spu.setSpuCode(string(command.get("spuCode")));
        applySpu(command, spu);
        spuMapper.insert(spu);
        replaceCategories(spu.getId(), categories);
        return spu(spu.getId());
    }

    @Transactional
    public DrugSpuView updateSpu(Long id, Map<String, Object> command) {
        DrugSpuEntity spu = spuEntity(id);
        applySpu(command, spu);
        spu.setVersion(spu.getVersion() == null ? 1 : spu.getVersion() + 1);
        spuMapper.updateById(spu);
        if (command.containsKey("categoryIds")) replaceCategories(id, categoryIds(command));
        return spu(id);
    }

    public void deleteSpu(Long id) {
        if (spuMapper.softDelete(id) != 1) throw new BusinessException("RESOURCE_NOT_FOUND", "药品不存在");
    }

    public PageResult<DrugSkuView> skuPage(int current, int size) {
        int pageCurrent = pageCurrent(current);
        int pageSize = pageSize(size);
        List<DrugSkuView> records = new ArrayList<DrugSkuView>();
        for (DrugSkuEntity entity : skuMapper.selectAdminPage(offset(pageCurrent, pageSize), pageSize)) {
            records.add(adminSkuView(entity));
        }
        return new PageResult<DrugSkuView>(pageCurrent, pageSize, skuMapper.countAdmin(), records);
    }

    public DrugSkuView sku(Long id) {
        DrugSkuEntity sku = skuMapper.selectActiveById(id);
        if (sku == null) throw new BusinessException("RESOURCE_NOT_FOUND", "SKU 不存在");
        return adminSkuView(sku);
    }

    @Transactional
    public DrugSkuView createSku(Map<String, Object> command) {
        Long spuId = longValue(command.get("spuId"), null);
        spuEntity(spuId);
        DrugSkuEntity sku = new DrugSkuEntity();
        sku.setSpuId(spuId);
        sku.setSkuCode(string(command.get("skuCode")));
        applySku(command, sku);
        skuMapper.insert(sku);
        inventoryClient.initialize(sku.getId(), intValue(command.get("stockQuantity"), 0),
                intValue(command.get("warningThreshold"), 10));
        return sku(sku.getId());
    }

    public DrugSkuView updateSku(Long id, Map<String, Object> command) {
        DrugSkuEntity sku = skuMapper.selectActiveById(id);
        if (sku == null) throw new BusinessException("RESOURCE_NOT_FOUND", "SKU 不存在");
        applySku(command, sku);
        sku.setVersion(sku.getVersion() == null ? 1 : sku.getVersion() + 1);
        skuMapper.updateById(sku);
        return sku(id);
    }

    public void deleteSku(Long id) {
        if (skuMapper.softDelete(id) != 1) throw new BusinessException("RESOURCE_NOT_FOUND", "SKU 不存在");
    }

    public PageResult<DrugCategoryRelationView> relationPage(int current, int size) {
        int pageCurrent = pageCurrent(current);
        int pageSize = pageSize(size);
        List<DrugCategoryRelationView> records = new ArrayList<DrugCategoryRelationView>();
        for (DrugCategoryRelationEntity entity : relationMapper.selectPage(
                offset(pageCurrent, pageSize), pageSize)) records.add(toView(entity));
        return new PageResult<DrugCategoryRelationView>(pageCurrent, pageSize,
                relationMapper.countAll(), records);
    }

    public DrugCategoryRelationView createRelation(Map<String, Object> command) {
        DrugCategoryRelationEntity relation = relation(command);
        relationMapper.insert(relation);
        return toView(relationMapper.selectById(relation.getId()));
    }

    public DrugCategoryRelationView updateRelation(Long id, Map<String, Object> command) {
        if (relationMapper.selectById(id) == null) {
            throw new BusinessException("RESOURCE_NOT_FOUND", "分类关系不存在");
        }
        DrugCategoryRelationEntity relation = relation(command);
        relation.setId(id);
        relationMapper.updateById(relation);
        return toView(relationMapper.selectById(id));
    }

    public void deleteRelation(Long id) {
        relationMapper.deleteById(id);
    }

    public List<DrugSpuView> spusByCategory(Long categoryId) {
        List<DrugSpuView> result = new ArrayList<DrugSpuView>();
        for (DrugSpuEntity entity : spuMapper.selectByCategoryId(categoryId)) {
            result.add(catalogService.toView(entity));
        }
        return result;
    }

    public void replaceSpuCategories(Long spuId, Map<String, Object> command) {
        spuEntity(spuId);
        replaceCategories(spuId, categoryIds(command));
    }

    public PageResult<DrugImageView> imagePage(int current, int size) {
        int pageCurrent = pageCurrent(current);
        int pageSize = pageSize(size);
        List<DrugImageView> records = new ArrayList<DrugImageView>();
        for (DrugImageEntity entity : imageMapper.selectMetadataPage(
                offset(pageCurrent, pageSize), pageSize)) records.add(catalogService.toView(entity, true));
        return new PageResult<DrugImageView>(pageCurrent, pageSize, imageMapper.countAll(), records);
    }

    public DrugImageView image(Long id) {
        DrugImageEntity entity = imageMapper.selectContent(id);
        if (entity == null) throw new BusinessException("RESOURCE_NOT_FOUND", "图片不存在");
        return catalogService.toView(entity, true);
    }

    public DrugImageView updateImage(Long id, Map<String, Object> command) {
        DrugImageEntity image = imageMapper.selectContent(id);
        if (image == null) throw new BusinessException("RESOURCE_NOT_FOUND", "图片不存在");
        image.setSpuId(longValue(command.get("spuId"), null));
        image.setSkuId(longValue(command.get("skuId"), null));
        image.setImageType(string(value(command, "imageType", "DETAIL")));
        image.setSort(intValue(command.get("sort"), 0));
        imageMapper.updateById(image);
        return image(id);
    }

    public void deleteImage(Long id) {
        imageMapper.deleteById(id);
    }

    private DrugCategoryEntity categoryEntity(Long id) {
        DrugCategoryEntity category = id == null ? null : categoryMapper.selectActiveById(id);
        if (category == null) throw new BusinessException("RESOURCE_NOT_FOUND", "分类不存在");
        return category;
    }

    private DrugSpuEntity spuEntity(Long id) {
        DrugSpuEntity spu = id == null ? null : spuMapper.selectActiveById(id);
        if (spu == null) throw new BusinessException("RESOURCE_NOT_FOUND", "药品不存在");
        return spu;
    }

    private void applySpu(Map<String, Object> command, DrugSpuEntity spu) {
        spu.setGenericName(string(command.get("genericName")));
        spu.setTradeName(string(command.get("tradeName")));
        spu.setBrandName(string(command.get("brandName")));
        spu.setApprovalNumber(string(command.get("approvalNumber")));
        spu.setManufacturer(string(command.get("manufacturer")));
        spu.setOtcType(string(value(command, "otcType", "OTC_B")));
        spu.setDosageForm(string(command.get("dosageForm")));
        spu.setIndications(string(command.get("indications")));
        spu.setContraindications(string(command.get("contraindications")));
        spu.setDosage(string(command.get("dosage")));
        spu.setPrecautions(string(command.get("precautions")));
        spu.setSearchKeywords(string(command.get("searchKeywords")));
        spu.setStatus(string(value(command, "status", "DRAFT")));
        spu.setSort(intValue(command.get("sort"), 0));
    }

    private void applySku(Map<String, Object> command, DrugSkuEntity sku) {
        sku.setBarcode(string(command.get("barcode")));
        sku.setSpecification(string(command.get("specification")));
        sku.setPackageUnit(string(command.get("packageUnit")));
        sku.setSalePrice(decimal(command.get("salePrice")));
        sku.setMarketPrice(decimal(command.get("marketPrice")));
        sku.setMinPurchaseQuantity(intValue(command.get("minPurchaseQuantity"), 1));
        sku.setMaxPurchaseQuantity(intValue(command.get("maxPurchaseQuantity"), 99));
        sku.setStatus(intValue(command.get("status"), 0));
        sku.setSort(intValue(command.get("sort"), 0));
    }

    private DrugSkuView adminSkuView(DrugSkuEntity entity) {
        DrugSkuView view = catalogService.toView(entity);
        try {
            InventoryAvailability inventory = inventoryClient.availability(entity.getId());
            view.setStockQuantity(inventory.getStockQuantity());
            view.setLockedQuantity(inventory.getLockedQuantity());
            view.setWarningThreshold(inventory.getWarningThreshold());
            view.setAvailableStock(inventory.getAvailableQuantity());
            view.setInStock(inventory.getAvailableQuantity() > 0);
        } catch (Exception exception) {
            view.setStockQuantity(0);
            view.setLockedQuantity(0);
            view.setWarningThreshold(0);
            view.setAvailableStock(0);
            view.setInStock(false);
            view.setInventoryUnavailable(true);
        }
        return view;
    }

    private DrugCategoryRelationEntity relation(Map<String, Object> command) {
        Long spuId = longValue(command.get("spuId"), null);
        Long categoryId = longValue(command.get("categoryId"), null);
        spuEntity(spuId);
        categoryEntity(categoryId);
        DrugCategoryRelationEntity relation = new DrugCategoryRelationEntity();
        relation.setSpuId(spuId);
        relation.setCategoryId(categoryId);
        return relation;
    }

    private DrugCategoryRelationView toView(DrugCategoryRelationEntity entity) {
        DrugCategoryRelationView view = new DrugCategoryRelationView();
        BeanUtils.copyProperties(entity, view);
        return view;
    }

    private void validateParent(Long id, Long parentId, int status) {
        if (parentId == null || parentId == 0) return;
        if (parentId.equals(id)) throw new BusinessException("CATEGORY_CYCLE", "分类不能作为自己的父分类");
        DrugCategoryEntity parent = categoryEntity(parentId);
        if (status == 1 && !Integer.valueOf(1).equals(parent.getStatus())) {
            throw new BusinessException("PARENT_DISABLED", "父分类禁用时不能启用子分类");
        }
        Long current = parentId;
        while (current != null && current != 0) {
            if (current.equals(id)) throw new BusinessException("CATEGORY_CYCLE", "分类层级不能形成循环");
            DrugCategoryEntity currentCategory = categoryMapper.selectActiveById(current);
            current = currentCategory == null ? 0L : currentCategory.getParentId();
        }
    }

    private void disableChildren(Long parentId) {
        for (DrugCategoryEntity child : categoryMapper.selectChildren(parentId)) {
            categoryMapper.disable(child.getId());
            disableChildren(child.getId());
        }
    }

    private void replaceCategories(Long spuId, List<Long> categories) {
        if (categories.isEmpty()) throw new BusinessException("CATEGORY_REQUIRED", "药品至少关联一个分类");
        relationMapper.deleteBySpuId(spuId);
        for (Long categoryId : categories) {
            categoryEntity(categoryId);
            DrugCategoryRelationEntity relation = new DrugCategoryRelationEntity();
            relation.setSpuId(spuId);
            relation.setCategoryId(categoryId);
            relationMapper.insert(relation);
        }
    }

    @SuppressWarnings("unchecked")
    private List<Long> categoryIds(Map<String, Object> command) {
        Object raw = command.get("categoryIds");
        List<Long> result = new ArrayList<Long>();
        if (raw instanceof List) {
            for (Object item : (List<Object>) raw) result.add(longValue(item, null));
        }
        return result;
    }

    private int pageCurrent(int current) { return Math.max(current, 1); }
    private int pageSize(int size) { return Math.min(Math.max(size, 1), 100); }
    private int offset(int current, int size) { return (current - 1) * size; }
    private Object value(Map<String, Object> map, String key, Object fallback) {
        return map.get(key) == null ? fallback : map.get(key);
    }
    private String string(Object value) { return value == null ? null : String.valueOf(value); }
    private int intValue(Object value, int fallback) {
        return value == null ? fallback : (value instanceof Number
                ? ((Number) value).intValue() : Integer.parseInt(String.valueOf(value)));
    }
    private Long longValue(Object value, Long fallback) {
        return value == null ? fallback : (value instanceof Number
                ? ((Number) value).longValue() : Long.valueOf(String.valueOf(value)));
    }
    private BigDecimal decimal(Object value) {
        return value == null || String.valueOf(value).isEmpty() ? null : new BigDecimal(String.valueOf(value));
    }
}

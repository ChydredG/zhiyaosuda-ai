package com.medicine.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.medicine.common.exception.BusinessException;
import com.medicine.mapper.DrugCategoryMapper;
import com.medicine.mapper.DrugCategoryRelationMapper;
import com.medicine.mapper.DrugImageMapper;
import com.medicine.mapper.DrugSkuMapper;
import com.medicine.mapper.DrugSpuMapper;
import com.medicine.pojo.entity.DrugCategory;
import com.medicine.pojo.entity.DrugCategoryRelation;
import com.medicine.pojo.entity.DrugImage;
import com.medicine.pojo.entity.DrugSku;
import com.medicine.pojo.entity.DrugSpu;
import com.medicine.pojo.vo.DrugCategoryVO;
import com.medicine.pojo.vo.DrugImageVO;
import com.medicine.pojo.vo.DrugSpuVO;
import com.medicine.pojo.vo.PageVO;
import com.medicine.pojo.vo.UserDrugDetailVO;
import com.medicine.pojo.vo.UserDrugListItemVO;
import com.medicine.pojo.vo.UserDrugSkuVO;
import com.medicine.service.UserDrugCatalogService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class UserDrugCatalogServiceImpl implements UserDrugCatalogService {

    private static final long MAX_PAGE_SIZE = 40L;
    private static final Set<String> ALLOWED_SORTS = new LinkedHashSet<String>(
            Arrays.asList("default", "priceAsc", "salesDesc"));

    private final DrugSpuMapper spuMapper;
    private final DrugSkuMapper skuMapper;
    private final DrugCategoryMapper categoryMapper;
    private final DrugCategoryRelationMapper relationMapper;
    private final DrugImageMapper imageMapper;

    public UserDrugCatalogServiceImpl(DrugSpuMapper spuMapper,
                                      DrugSkuMapper skuMapper,
                                      DrugCategoryMapper categoryMapper,
                                      DrugCategoryRelationMapper relationMapper,
                                      DrugImageMapper imageMapper) {
        this.spuMapper = spuMapper;
        this.skuMapper = skuMapper;
        this.categoryMapper = categoryMapper;
        this.relationMapper = relationMapper;
        this.imageMapper = imageMapper;
    }

    @Override
    public PageVO<UserDrugListItemVO> page(Long categoryId, String keyword, String sort,
                                           long current, long size) {
        long safeCurrent = Math.max(current, 1L);
        long safeSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);
        String safeSort = ALLOWED_SORTS.contains(sort) ? sort : "default";
        List<DrugCategory> activeCategories = listActiveCategories();
        List<Long> categoryIds = resolveCategoryIds(categoryId, activeCategories);
        List<String> keywordTerms = splitKeyword(keyword);

        IPage<Long> idPage = spuMapper.selectUserCatalogSpuIdPage(
                new Page<Long>(safeCurrent, safeSize), categoryIds, keywordTerms, safeSort);
        List<Long> spuIds = idPage.getRecords();
        List<UserDrugListItemVO> records = spuIds.isEmpty()
                ? Collections.emptyList()
                : assembleListItems(spuIds);
        return PageVO.<UserDrugListItemVO>builder()
                .current(idPage.getCurrent())
                .size(idPage.getSize())
                .total(idPage.getTotal())
                .pages(idPage.getPages())
                .records(records)
                .build();
    }

    @Override
    public UserDrugDetailVO detail(Long spuId) {
        DrugSpu spu = spuMapper.selectById(spuId);
        if (spu == null || !"ON_SALE".equals(spu.getStatus())) {
            throw new BusinessException("DRUG_NOT_AVAILABLE", "药品不存在或已下架");
        }
        List<DrugCategory> activeCategories = listActiveCategories();
        Map<Long, DrugCategory> categoryMap = activeCategories.stream()
                .collect(Collectors.toMap(DrugCategory::getId, Function.identity()));
        List<DrugCategoryRelation> relations = relationMapper.selectList(
                new LambdaQueryWrapper<DrugCategoryRelation>().eq(DrugCategoryRelation::getSpuId, spuId));
        List<DrugCategoryVO> categoryVos = relations.stream()
                .map(relation -> categoryMap.get(relation.getCategoryId()))
                .filter(category -> category != null)
                .sorted(Comparator.comparing(DrugCategory::getSort).thenComparing(DrugCategory::getId))
                .map(this::toCategoryVo)
                .collect(Collectors.toList());
        if (categoryVos.isEmpty()) {
            throw new BusinessException("DRUG_NOT_AVAILABLE", "药品所属分类已停用");
        }

        List<UserDrugSkuVO> skus = listActiveSkus(Collections.singletonList(spuId)).stream()
                .sorted(skuComparator())
                .map(this::toUserSkuVo)
                .collect(Collectors.toList());
        if (skus.isEmpty()) {
            throw new BusinessException("DRUG_NOT_AVAILABLE", "药品暂无启用规格");
        }
        List<DrugImageVO> images = listImages(Collections.singletonList(spuId)).stream()
                .sorted(imageComparator())
                .map(this::toImageVo)
                .collect(Collectors.toList());
        return UserDrugDetailVO.builder()
                .spu(toSpuVo(spu))
                .categories(categoryVos)
                .skus(skus)
                .images(images)
                .build();
    }

    private List<UserDrugListItemVO> assembleListItems(List<Long> spuIds) {
        Map<Long, DrugSpu> spuMap = spuMapper.selectByIds(spuIds).stream()
                .collect(Collectors.toMap(DrugSpu::getId, Function.identity()));
        List<DrugSku> skus = listActiveSkus(spuIds);
        List<DrugImage> images = listImages(spuIds);
        List<DrugCategoryRelation> relations = relationMapper.selectList(
                new LambdaQueryWrapper<DrugCategoryRelation>().in(DrugCategoryRelation::getSpuId, spuIds));

        Map<Long, List<DrugSku>> skuMap = skus.stream()
                .collect(Collectors.groupingBy(DrugSku::getSpuId));
        Map<Long, List<DrugImage>> imageMap = images.stream()
                .collect(Collectors.groupingBy(DrugImage::getSpuId));
        Map<Long, List<Long>> categoryMap = relations.stream()
                .collect(Collectors.groupingBy(DrugCategoryRelation::getSpuId,
                        LinkedHashMap::new,
                        Collectors.mapping(DrugCategoryRelation::getCategoryId, Collectors.toList())));

        List<UserDrugListItemVO> records = new ArrayList<UserDrugListItemVO>();
        for (Long spuId : spuIds) {
            DrugSpu spu = spuMap.get(spuId);
            if (spu == null) {
                continue;
            }
            List<DrugSku> spuSkus = skuMap.getOrDefault(spuId, Collections.emptyList());
            DrugSku preferredSku = spuSkus.stream()
                    .sorted(Comparator.comparing((DrugSku sku) -> availableStock(sku) <= 0)
                            .thenComparing(DrugSku::getSalePrice)
                            .thenComparing(DrugSku::getSort)
                            .thenComparing(DrugSku::getId))
                    .findFirst()
                    .orElse(null);
            DrugImage cover = imageMap.getOrDefault(spuId, Collections.emptyList()).stream()
                    .sorted(imageComparator())
                    .findFirst()
                    .orElse(null);
            records.add(UserDrugListItemVO.builder()
                    .id(spu.getId())
                    .spuCode(spu.getSpuCode())
                    .genericName(spu.getGenericName())
                    .tradeName(spu.getTradeName())
                    .brandName(spu.getBrandName())
                    .manufacturer(spu.getManufacturer())
                    .otcType(spu.getOtcType())
                    .dosageForm(spu.getDosageForm())
                    .activeIngredients(spu.getActiveIngredients())
                    .indications(spu.getIndications())
                    .salesCount(spu.getSalesCount())
                    .categoryIds(categoryMap.getOrDefault(spuId, Collections.emptyList()))
                    .preferredSku(preferredSku == null ? null : toUserSkuVo(preferredSku))
                    .coverImageUrl(cover == null ? null : imageContentUrl(cover.getId()))
                    .inStock(spuSkus.stream().anyMatch(sku -> availableStock(sku) > 0))
                    .build());
        }
        return records;
    }

    private List<DrugSku> listActiveSkus(List<Long> spuIds) {
        return skuMapper.selectList(new LambdaQueryWrapper<DrugSku>()
                .in(DrugSku::getSpuId, spuIds)
                .eq(DrugSku::getStatus, 1));
    }

    private List<DrugImage> listImages(List<Long> spuIds) {
        return imageMapper.selectList(new LambdaQueryWrapper<DrugImage>()
                .in(DrugImage::getSpuId, spuIds));
    }

    private List<DrugCategory> listActiveCategories() {
        return categoryMapper.selectList(new LambdaQueryWrapper<DrugCategory>()
                .eq(DrugCategory::getStatus, 1)
                .orderByAsc(DrugCategory::getSort)
                .orderByAsc(DrugCategory::getId));
    }

    private List<Long> resolveCategoryIds(Long categoryId, List<DrugCategory> categories) {
        if (categoryId == null) {
            return Collections.emptyList();
        }
        if (categories.stream().noneMatch(category -> categoryId.equals(category.getId()))) {
            throw new BusinessException("DRUG_CATEGORY_NOT_AVAILABLE", "药品分类不存在或已停用");
        }
        Set<Long> ids = new LinkedHashSet<Long>();
        ids.add(categoryId);
        boolean changed;
        do {
            changed = false;
            for (DrugCategory category : categories) {
                if (ids.contains(category.getParentId()) && ids.add(category.getId())) {
                    changed = true;
                }
            }
        } while (changed);
        return new ArrayList<Long>(ids);
    }

    private List<String> splitKeyword(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return Collections.emptyList();
        }
        return Arrays.stream(keyword.trim().split("\\s+"))
                .filter(StringUtils::hasText)
                .limit(5)
                .collect(Collectors.toList());
    }

    private Comparator<DrugSku> skuComparator() {
        return Comparator.comparing(DrugSku::getSort)
                .thenComparing(DrugSku::getSalePrice)
                .thenComparing(DrugSku::getId);
    }

    private Comparator<DrugImage> imageComparator() {
        return Comparator.comparingInt(this::imagePriority)
                .thenComparing(DrugImage::getSort)
                .thenComparing(DrugImage::getId);
    }

    private int imagePriority(DrugImage image) {
        if (image.getSkuId() == null && "MAIN".equals(image.getImageType())) return 0;
        if (image.getSkuId() == null) return 1;
        if ("MAIN".equals(image.getImageType())) return 2;
        return 3;
    }

    private int availableStock(DrugSku sku) {
        int stock = sku.getStockQuantity() == null ? 0 : sku.getStockQuantity();
        int locked = sku.getLockedQuantity() == null ? 0 : sku.getLockedQuantity();
        return Math.max(stock - locked, 0);
    }

    private UserDrugSkuVO toUserSkuVo(DrugSku sku) {
        int availableStock = availableStock(sku);
        return UserDrugSkuVO.builder()
                .id(sku.getId())
                .skuCode(sku.getSkuCode())
                .barcode(sku.getBarcode())
                .specification(sku.getSpecification())
                .packageUnit(sku.getPackageUnit())
                .salePrice(sku.getSalePrice())
                .marketPrice(sku.getMarketPrice())
                .availableStock(availableStock)
                .minPurchaseQuantity(sku.getMinPurchaseQuantity())
                .maxPurchaseQuantity(sku.getMaxPurchaseQuantity())
                .salesCount(sku.getSalesCount())
                .inStock(availableStock > 0)
                .build();
    }

    private DrugSpuVO toSpuVo(DrugSpu entity) {
        DrugSpuVO vo = new DrugSpuVO();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }

    private DrugCategoryVO toCategoryVo(DrugCategory entity) {
        DrugCategoryVO vo = new DrugCategoryVO();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }

    private DrugImageVO toImageVo(DrugImage entity) {
        DrugImageVO vo = new DrugImageVO();
        BeanUtils.copyProperties(entity, vo);
        vo.setContentUrl(imageContentUrl(entity.getId()));
        return vo;
    }

    private String imageContentUrl(Long imageId) {
        return "/api/user/catalog/images/" + imageId + "/content";
    }
}

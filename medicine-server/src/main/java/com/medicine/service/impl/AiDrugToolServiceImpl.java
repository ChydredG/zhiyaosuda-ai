package com.medicine.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.medicine.common.exception.BusinessException;
import com.medicine.mapper.DrugSkuMapper;
import com.medicine.mapper.DrugSpuMapper;
import com.medicine.pojo.agent.tools.AiDrugDetailVO;
import com.medicine.pojo.agent.tools.AiDrugSearchRecordVO;
import com.medicine.pojo.agent.tools.AiDrugSearchRequest;
import com.medicine.pojo.agent.tools.AiDrugSearchResponseVO;
import com.medicine.pojo.agent.tools.AiDrugSkuVO;
import com.medicine.pojo.entity.DrugSku;
import com.medicine.pojo.entity.DrugSpu;
import com.medicine.service.AiDrugToolService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AiDrugToolServiceImpl implements AiDrugToolService {

    private final DrugSpuMapper drugSpuMapper;
    private final DrugSkuMapper drugSkuMapper;

    public AiDrugToolServiceImpl(DrugSpuMapper drugSpuMapper,
                                 DrugSkuMapper drugSkuMapper) {
        this.drugSpuMapper = drugSpuMapper;
        this.drugSkuMapper = drugSkuMapper;
    }

    @Override
    public AiDrugDetailVO detail(Long spuId) {
        DrugSpu spu = getVisibleOtcSpu(spuId);

        return AiDrugDetailVO.builder()
                .spuId(spu.getId())
                .genericName(spu.getGenericName())
                .tradeName(spu.getTradeName())
                .brandName(spu.getBrandName())
                .approvalNumber(spu.getApprovalNumber())
                .manufacturer(spu.getManufacturer())
                .otcType(spu.getOtcType())
                .dosageForm(spu.getDosageForm())
                .activeIngredients(spu.getActiveIngredients())
                .indications(spu.getIndications())
                .contraindications(spu.getContraindications())
                .dosage(spu.getDosage())
                .adverseReactions(spu.getAdverseReactions())
                .interactions(spu.getInteractions())
                .precautions(spu.getPrecautions())
                .specialPopulations(spu.getSpecialPopulations())
                .storageCondition(spu.getStorageCondition())
                .build();
    }

    @Override
    public List<AiDrugSkuVO> listAvailableSkus(Long spuId) {
        // SKU 接口也先校验 SPU，防止读取下架药品或处方药的规格。
        getVisibleOtcSpu(spuId);

        List<DrugSku> skus = drugSkuMapper.selectList(
                new LambdaQueryWrapper<DrugSku>()
                        .eq(DrugSku::getSpuId, spuId)
                        .eq(DrugSku::getStatus, 1)
                        .orderByAsc(DrugSku::getSort)
                        .orderByAsc(DrugSku::getSalePrice)
                        .orderByAsc(DrugSku::getId)
        );

        return skus.stream()
                .filter(sku -> availableStock(sku) > 0)
                .map(this::toSkuVO)
                .collect(Collectors.toList());
    }

    private DrugSpu getVisibleOtcSpu(Long spuId) {
        if (spuId == null || spuId <= 0) {
            throw new BusinessException(
                    "AI_DRUG_ID_INVALID",
                    "药品编号不合法"
            );
        }

        DrugSpu spu = drugSpuMapper.selectAiVisibleSpuById(spuId);
        if (spu == null) {
            throw new BusinessException(
                    "AI_DRUG_NOT_AVAILABLE",
                    "药品不存在、已下架或不属于可查询的非处方药"
            );
        }
        return spu;
    }

    private int availableStock(DrugSku sku) {
        int stock = sku.getStockQuantity() == null ? 0 : sku.getStockQuantity();
        int locked = sku.getLockedQuantity() == null ? 0 : sku.getLockedQuantity();
        return Math.max(stock - locked, 0);
    }

    private AiDrugSkuVO toSkuVO(DrugSku sku) {
        int available = availableStock(sku);
        return AiDrugSkuVO.builder()
                .skuId(sku.getId())
                .spuId(sku.getSpuId())
                .specification(sku.getSpecification())
                .packageUnit(sku.getPackageUnit())
                .salePrice(sku.getSalePrice())
                .marketPrice(sku.getMarketPrice())
                .availableStock(available)
                .minPurchaseQuantity(sku.getMinPurchaseQuantity())
                .maxPurchaseQuantity(sku.getMaxPurchaseQuantity())
                .inStock(available > 0)
                .build();
    }

    @Override
    public AiDrugSearchResponseVO search(AiDrugSearchRequest request) {

        List<String> terms = normalizeTerms(request.getTerms());
        int limit = normalizeLimit(request.getLimit());

        if (terms.isEmpty()) {
            throw new BusinessException(
                    "AI_DRUG_SEARCH_TERMS_EMPTY",
                    "有效搜索词不能为空"
            );
        }

        List<Long> spuIds =
                drugSpuMapper.selectAiSearchSpuIds(terms, limit);

        if (spuIds.isEmpty()) {
            return AiDrugSearchResponseVO.builder()
                    .available(true)
                    .records(Collections.emptyList())
                    .build();
        }

        List<DrugSpu> spus = drugSpuMapper.selectBatchIds(spuIds);

        /*
         * selectBatchIds 不保证返回顺序，
         * 所以先转成 Map，再按照 spuIds 的搜索顺序组装。
         */
        Map<Long, DrugSpu> spuMap = spus.stream()
                .collect(Collectors.toMap(
                        DrugSpu::getId,
                        Function.identity()
                ));

        List<AiDrugSearchRecordVO> records = spuIds.stream()
                .map(spuMap::get)
                .filter(spu -> spu != null)
                .map(this::toSearchRecord)
                .collect(Collectors.toList());

        return AiDrugSearchResponseVO.builder()
                .available(true)
                .records(records)
                .build();
    }

    private List<String> normalizeTerms(List<String> originalTerms) {
        if (originalTerms == null) {
            return Collections.emptyList();
        }

        return originalTerms.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                // 单个关键词也要限制长度，防止异常大查询。
                .filter(term -> term.length() <= 50)
                .distinct()
                .limit(5)
                .collect(Collectors.toList());
    }

    private int normalizeLimit(Integer limit) {
        if (limit == null) {
            return 5;
        }
        return Math.min(Math.max(limit, 1), 10);
    }

    private AiDrugSearchRecordVO toSearchRecord(DrugSpu spu) {
        return AiDrugSearchRecordVO.builder()
                .spuId(spu.getId())
                .genericName(spu.getGenericName())
                .tradeName(spu.getTradeName())
                .brandName(spu.getBrandName())
                .manufacturer(spu.getManufacturer())
                .otcType(spu.getOtcType())
                .dosageForm(spu.getDosageForm())
                .activeIngredients(spu.getActiveIngredients())
                .indications(spu.getIndications())
                // Mapper 已保证至少存在一个有库存的启用 SKU。
                .hasAvailableSku(true)
                .build();
    }
}

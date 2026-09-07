package com.medicine.service.impl;

import com.medicine.common.exception.BusinessException;
import com.medicine.mapper.DrugSpuMapper;
import com.medicine.pojo.agent.tools.AiDrugSearchRecordVO;
import com.medicine.pojo.agent.tools.AiDrugSearchRequest;
import com.medicine.pojo.agent.tools.AiDrugSearchResponseVO;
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

    public AiDrugToolServiceImpl(DrugSpuMapper drugSpuMapper) {
        this.drugSpuMapper = drugSpuMapper;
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

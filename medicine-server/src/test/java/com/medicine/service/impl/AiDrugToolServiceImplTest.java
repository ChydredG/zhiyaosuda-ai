package com.medicine.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medicine.common.exception.BusinessException;
import com.medicine.mapper.DrugSkuMapper;
import com.medicine.mapper.DrugSpuMapper;
import com.medicine.pojo.agent.tools.AiDrugDetailVO;
import com.medicine.pojo.agent.tools.AiDrugSearchRequest;
import com.medicine.pojo.agent.tools.AiDrugSearchResponseVO;
import com.medicine.pojo.agent.tools.AiDrugSkuVO;
import com.medicine.pojo.entity.DrugSku;
import com.medicine.pojo.entity.DrugSpu;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiDrugToolServiceImplTest {

    @Mock
    private DrugSpuMapper drugSpuMapper;

    @Mock
    private DrugSkuMapper drugSkuMapper;

    private AiDrugToolServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AiDrugToolServiceImpl(drugSpuMapper, drugSkuMapper);
    }

    @Test
    void shouldRejectRequestWithoutEffectiveTerms() {
        AiDrugSearchRequest request = request(
                Arrays.asList(" ", repeat("a", 51)),
                5);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.search(request));

        assertEquals("AI_DRUG_SEARCH_TERMS_EMPTY", exception.getCode());
        verify(drugSpuMapper, never()).selectAiSearchSpuIds(anyList(), anyInt());
    }

    @Test
    void shouldNormalizeTermsAndLimitBeforeQuerying() {
        AiDrugSearchRequest request = request(
                Arrays.asList(" 感冒 ", "感冒", "", "发热"),
                99);
        when(drugSpuMapper.selectAiSearchSpuIds(anyList(), anyInt()))
                .thenReturn(Collections.emptyList());

        AiDrugSearchResponseVO response = service.search(request);

        ArgumentCaptor<List<String>> termsCaptor = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<Integer> limitCaptor = ArgumentCaptor.forClass(Integer.class);
        verify(drugSpuMapper).selectAiSearchSpuIds(
                termsCaptor.capture(), limitCaptor.capture());

        assertEquals(Arrays.asList("感冒", "发热"), termsCaptor.getValue());
        assertEquals(10, limitCaptor.getValue());
        assertTrue(response.getAvailable());
        assertTrue(response.getRecords().isEmpty());
    }

    @Test
    void shouldKeepMapperOrderWhenBuildingRecords() {
        AiDrugSearchRequest request = request(Collections.singletonList("感冒"), 5);
        when(drugSpuMapper.selectAiSearchSpuIds(anyList(), anyInt()))
                .thenReturn(Arrays.asList(2L, 1L));
        when(drugSpuMapper.selectBatchIds(anyCollection()))
                .thenReturn(Arrays.asList(
                        spu(1L, "药品一"),
                        spu(2L, "药品二")));

        AiDrugSearchResponseVO response = service.search(request);

        assertEquals(2, response.getRecords().size());
        assertEquals(2L, response.getRecords().get(0).getSpuId());
        assertEquals(1L, response.getRecords().get(1).getSpuId());
        assertEquals("药品二", response.getRecords().get(0).getGenericName());
        assertTrue(response.getRecords().get(0).getHasAvailableSku());

        ArgumentCaptor<Collection> idsCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(drugSpuMapper).selectBatchIds(idsCaptor.capture());
        assertEquals(Arrays.asList(2L, 1L), idsCaptor.getValue());
    }

    @Test
    void shouldReturnControlledDrugDetail() {
        DrugSpu spu = spu(12L, "感冒灵颗粒");
        spu.setApprovalNumber("国药准字测试号");
        spu.setDosage("开水冲服");
        when(drugSpuMapper.selectAiVisibleSpuById(12L)).thenReturn(spu);

        AiDrugDetailVO detail = service.detail(12L);

        assertEquals(12L, detail.getSpuId());
        assertEquals("感冒灵颗粒", detail.getGenericName());
        assertEquals("国药准字测试号", detail.getApprovalNumber());
        assertEquals("开水冲服", detail.getDosage());
    }

    @Test
    void shouldRejectInvisibleDrugDetail() {
        when(drugSpuMapper.selectAiVisibleSpuById(99L)).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.detail(99L));

        assertEquals("AI_DRUG_NOT_AVAILABLE", exception.getCode());
    }

    @Test
    void shouldOnlyReturnSkusWithAvailableStock() {
        when(drugSpuMapper.selectAiVisibleSpuById(12L))
                .thenReturn(spu(12L, "感冒灵颗粒"));
        when(drugSkuMapper.selectList(any())).thenReturn(Arrays.asList(
                sku(101L, 12L, 10, 2),
                sku(102L, 12L, 5, 5)
        ));

        List<AiDrugSkuVO> result = service.listAvailableSkus(12L);

        assertEquals(1, result.size());
        assertEquals(101L, result.get(0).getSkuId());
        assertEquals(8, result.get(0).getAvailableStock());
        assertFalse(result.isEmpty());
    }

    private AiDrugSearchRequest request(List<String> terms, Integer limit) {
        AiDrugSearchRequest request = new AiDrugSearchRequest();
        request.setTerms(terms);
        request.setLimit(limit);
        return request;
    }

    private DrugSpu spu(Long id, String genericName) {
        return DrugSpu.builder()
                .id(id)
                .genericName(genericName)
                .tradeName(genericName + "商品名")
                .brandName("测试品牌")
                .manufacturer("测试厂家")
                .otcType("OTC_B")
                .dosageForm("片剂")
                .activeIngredients(new ObjectMapper().createArrayNode())
                .indications("测试适应症")
                .build();
    }

    private DrugSku sku(Long id, Long spuId, int stock, int locked) {
        return DrugSku.builder()
                .id(id)
                .spuId(spuId)
                .specification("10袋/盒")
                .packageUnit("盒")
                .salePrice(new BigDecimal("19.90"))
                .marketPrice(new BigDecimal("22.00"))
                .stockQuantity(stock)
                .lockedQuantity(locked)
                .minPurchaseQuantity(1)
                .maxPurchaseQuantity(10)
                .status(1)
                .sort(0)
                .build();
    }

    private String repeat(String value, int count) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < count; i++) {
            builder.append(value);
        }
        return builder.toString();
    }
}

package com.medicine.controller.internal;

import com.medicine.controller.common.GlobalExceptionHandler;
import com.medicine.pojo.agent.tools.AiDrugDetailVO;
import com.medicine.pojo.agent.tools.AiDrugSearchRecordVO;
import com.medicine.pojo.agent.tools.AiDrugSearchResponseVO;
import com.medicine.pojo.agent.tools.AiDrugSkuVO;
import com.medicine.service.AiDrugToolService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AiToolsControllerTest {

    @Mock
    private AiDrugToolService aiDrugToolService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
                .standaloneSetup(new AiToolsController(aiDrugToolService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void shouldRejectEmptyTerms() throws Exception {
        mockMvc.perform(post("/api/internal/ai/tools/drugs/search")
                        .contentType("application/json")
                        .content("{\"terms\":[],\"limit\":5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"));

        verify(aiDrugToolService, never()).search(any());
    }

    @Test
    void shouldReturnCamelCaseSearchResult() throws Exception {
        AiDrugSearchRecordVO record = AiDrugSearchRecordVO.builder()
                .spuId(100L)
                .genericName("测试感冒药")
                .otcType("OTC_B")
                .hasAvailableSku(true)
                .build();
        when(aiDrugToolService.search(any())).thenReturn(
                AiDrugSearchResponseVO.builder()
                        .available(true)
                        .records(Collections.singletonList(record))
                        .build());

        mockMvc.perform(post("/api/internal/ai/tools/drugs/search")
                        .contentType("application/json")
                        .content("{\"terms\":[\"感冒\"],\"limit\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.records[0].spuId").value(100))
                .andExpect(jsonPath("$.records[0].genericName").value("测试感冒药"))
                .andExpect(jsonPath("$.records[0].hasAvailableSku").value(true));

        verify(aiDrugToolService).search(any());
    }

    @Test
    void shouldReturnCamelCaseDrugDetail() throws Exception {
        when(aiDrugToolService.detail(12L)).thenReturn(
                AiDrugDetailVO.builder()
                        .spuId(12L)
                        .genericName("感冒灵颗粒")
                        .approvalNumber("国药准字测试号")
                        .adverseReactions("偶见不适")
                        .build());

        mockMvc.perform(get("/api/internal/ai/tools/drugs/12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.spuId").value(12))
                .andExpect(jsonPath("$.genericName").value("感冒灵颗粒"))
                .andExpect(jsonPath("$.approvalNumber").value("国药准字测试号"))
                .andExpect(jsonPath("$.adverseReactions").value("偶见不适"));

        verify(aiDrugToolService).detail(12L);
    }

    @Test
    void shouldReturnAvailableDrugSkus() throws Exception {
        when(aiDrugToolService.listAvailableSkus(12L)).thenReturn(Arrays.asList(
                AiDrugSkuVO.builder()
                        .skuId(101L)
                        .spuId(12L)
                        .specification("10袋/盒")
                        .salePrice(new BigDecimal("19.90"))
                        .availableStock(8)
                        .inStock(true)
                        .build()
        ));

        mockMvc.perform(get("/api/internal/ai/tools/drugs/12/skus"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].skuId").value(101))
                .andExpect(jsonPath("$[0].spuId").value(12))
                .andExpect(jsonPath("$[0].availableStock").value(8))
                .andExpect(jsonPath("$[0].inStock").value(true));

        verify(aiDrugToolService).listAvailableSkus(eq(12L));
    }
}

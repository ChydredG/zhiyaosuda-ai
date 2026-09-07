package com.medicine.controller.internal;

import com.medicine.controller.common.GlobalExceptionHandler;
import com.medicine.pojo.agent.tools.AiDrugSearchRecordVO;
import com.medicine.pojo.agent.tools.AiDrugSearchResponseVO;
import com.medicine.service.AiDrugToolService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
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
}

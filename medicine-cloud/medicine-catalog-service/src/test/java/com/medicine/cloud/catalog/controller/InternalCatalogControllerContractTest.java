package com.medicine.cloud.catalog.controller;

import com.medicine.cloud.catalog.service.CatalogService;
import com.medicine.cloud.contract.catalog.AiCandidateBatch;
import static org.mockito.ArgumentMatchers.any;
import com.medicine.cloud.catalog.vo.DrugDetailView;
import com.medicine.cloud.catalog.vo.DrugSkuView;
import com.medicine.cloud.catalog.vo.DrugSpuView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class InternalCatalogControllerContractTest {
    @Mock
    private CatalogService catalogService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new InternalCatalogController(catalogService))
                .build();
    }

    @Test
    void searchMatchesAgentContract() throws Exception {
        DrugSpuView spu = sampleSpu();
        spu.setInStock(true);
        when(catalogService.aiSearch("感冒", 5)).thenReturn(Collections.singletonList(spu));

        mockMvc.perform(post("/api/internal/ai/tools/drugs/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"terms\":[\"感冒\"],\"limit\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.records[0].spuId").value(100))
                .andExpect(jsonPath("$.records[0].genericName").value("测试感冒药"))
                .andExpect(jsonPath("$.records[0].hasAvailableSku").value(true))
                .andExpect(jsonPath("$.records[0].id").doesNotExist())
                .andExpect(jsonPath("$.code").doesNotExist());

        verify(catalogService).aiSearch("感冒", 5);
    }

    @Test
    void detailMatchesAgentContract() throws Exception {
        DrugDetailView detail = new DrugDetailView();
        detail.setSpu(sampleSpu());
        detail.setSkus(Collections.<DrugSkuView>emptyList());
        when(catalogService.detail(100L)).thenReturn(detail);

        mockMvc.perform(get("/api/internal/ai/tools/drugs/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.spuId").value(100))
                .andExpect(jsonPath("$.genericName").value("测试感冒药"))
                .andExpect(jsonPath("$.approvalNumber").value("国药准字测试号"))
                .andExpect(jsonPath("$.spu").doesNotExist())
                .andExpect(jsonPath("$.code").doesNotExist());
    }

    @Test
    void skusMatchAgentContract() throws Exception {
        DrugSkuView sku = new DrugSkuView();
        sku.setId(200L);
        sku.setSpuId(100L);
        sku.setSpecification("10袋/盒");
        sku.setPackageUnit("盒");
        sku.setSalePrice(new BigDecimal("19.90"));
        sku.setMarketPrice(new BigDecimal("22.00"));
        sku.setAvailableStock(8);
        sku.setMinPurchaseQuantity(1);
        sku.setMaxPurchaseQuantity(10);
        sku.setInStock(true);

        DrugDetailView detail = new DrugDetailView();
        detail.setSpu(sampleSpu());
        detail.setSkus(Arrays.asList(sku));
        when(catalogService.detail(100L)).thenReturn(detail);

        mockMvc.perform(get("/api/internal/ai/tools/drugs/100/skus"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].skuId").value(200))
                .andExpect(jsonPath("$[0].spuId").value(100))
                .andExpect(jsonPath("$[0].salePrice").value(19.90))
                .andExpect(jsonPath("$[0].availableStock").value(8))
                .andExpect(jsonPath("$[0].inStock").value(true))
                .andExpect(jsonPath("$[0].id").doesNotExist());
    }

    @Test
    void acceptsExactPairsAndRejectsOversizedOrNullBatches() throws Exception {
        String url = "/internal/catalog/ai/candidates/verify";
        String item = "{\"spuId\":11,\"skuId\":101}";
        when(catalogService.verifyCandidate(any())).thenAnswer(call ->
                new AiCandidateBatch.Check(call.getArgument(0), AiCandidateBatch.Status.OK));
        mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON)
                .content("{\"items\":[" + item + "]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].spuId").value(11))
                .andExpect(jsonPath("$[0].skuId").value(101))
                .andExpect(jsonPath("$[0].status").value("OK"));
        for (String invalid : Arrays.asList("", "null", "{}", "{\"spuId\":11,\"skuId\":0}",
                String.join(",", Collections.nCopies(4, item)))) {
            mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"items\":[" + invalid + "]}")).andExpect(status().isBadRequest());
        }
    }

    private static DrugSpuView sampleSpu() {
        DrugSpuView spu = new DrugSpuView();
        spu.setId(100L);
        spu.setGenericName("测试感冒药");
        spu.setTradeName("测试商品名");
        spu.setBrandName("测试品牌");
        spu.setApprovalNumber("国药准字测试号");
        spu.setManufacturer("测试厂家");
        spu.setOtcType("OTC_B");
        spu.setDosageForm("颗粒剂");
        spu.setActiveIngredients("[\"测试成分\"]");
        spu.setIndications("测试适应症");
        spu.setContraindications("测试禁忌");
        spu.setDosage("开水冲服");
        spu.setPrecautions("请阅读说明书");
        spu.setStorageCondition("密封保存");
        return spu;
    }
}

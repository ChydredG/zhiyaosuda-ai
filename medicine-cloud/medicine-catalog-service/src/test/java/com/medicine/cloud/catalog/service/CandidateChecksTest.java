package com.medicine.cloud.catalog.service;

import com.medicine.cloud.catalog.client.InventoryClient;
import com.medicine.cloud.catalog.entity.DrugSkuEntity;
import com.medicine.cloud.catalog.entity.DrugSpuEntity;
import com.medicine.cloud.catalog.mapper.DrugSkuMapper;
import com.medicine.cloud.catalog.mapper.DrugSpuMapper;
import com.medicine.cloud.contract.catalog.AiCandidateBatch.Item;
import com.medicine.cloud.contract.catalog.AiCandidateBatch.Status;
import com.medicine.cloud.contract.inventory.InventoryAvailability;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CandidateChecksTest {
    private final DrugSpuMapper spus = mock(DrugSpuMapper.class);
    private final DrugSkuMapper skus = mock(DrugSkuMapper.class);
    private final InventoryClient inventory = mock(InventoryClient.class);
    private final CatalogService service = new CatalogService(null, spus, skus, null, inventory);
    private final Item candidate = new Item(11L, 101L);
    private final DrugSkuEntity sku = new DrugSkuEntity();
    private final DrugSpuEntity spu = new DrugSpuEntity();

    @BeforeEach
    void setup() {
        spu.setId(11L);
        spu.setStatus("ON_SALE");
        spu.setOtcType("OTC_A");
        sku.setId(101L);
        sku.setSpuId(11L);
        sku.setStatus(1);
        sku.setMinPurchaseQuantity(2);
        when(spus.selectOnSaleById(11L)).thenReturn(spu);
        when(skus.selectActiveById(101L)).thenReturn(sku);
    }

    @Test
    void rejectsWrongOwnerDisabledOrNonOtcBeforeInventory() {
        sku.setSpuId(22L);
        assertEquals(Status.NOT_ELIGIBLE, service.verifyCandidate(candidate).status);
        sku.setSpuId(11L);
        sku.setStatus(0);
        assertEquals(Status.NOT_ELIGIBLE, service.verifyCandidate(candidate).status);
        sku.setStatus(1);
        spu.setOtcType("RX");
        assertEquals(Status.NOT_ELIGIBLE, service.verifyCandidate(candidate).status);
        spu.setOtcType("OTC_B");
        spu.setStatus("OFF_SALE");
        assertEquals(Status.NOT_ELIGIBLE, service.verifyCandidate(candidate).status);
        verifyNoInteractions(inventory);
    }

    @Test
    void checksFreshStockAndDistinguishesDependencyFailure() {
        InventoryAvailability stock = new InventoryAvailability();
        stock.setSkuId(101L);
        when(inventory.availability(101L)).thenReturn(stock);
        stock.setAvailableQuantity(2);
        assertEquals(Status.OK, service.verifyCandidate(candidate).status);
        stock.setSkuId(102L);
        assertEquals(Status.INVENTORY_UNAVAILABLE, service.verifyCandidate(candidate).status);
        stock.setSkuId(101L);
        stock.setAvailableQuantity(1);
        assertEquals(Status.OUT_OF_STOCK, service.verifyCandidate(candidate).status);
        stock.setAvailableQuantity(0);
        assertEquals(Status.OUT_OF_STOCK, service.verifyCandidate(candidate).status);
        when(inventory.availability(101L)).thenThrow(new RuntimeException("timeout"));
        assertEquals(Status.INVENTORY_UNAVAILABLE, service.verifyCandidate(candidate).status);
    }
}

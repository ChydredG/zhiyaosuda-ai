package com.medicine.cloud.inventory.client;

import com.medicine.cloud.contract.catalog.SkuSnapshot;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

@FeignClient(name = "medicine-catalog-service")
public interface CatalogClient {
    @PostMapping("/internal/catalog/skus/snapshots")
    List<SkuSnapshot> skus(@RequestBody List<Long> skuIds);
}

package com.medicine.cloud.order.client;

import com.medicine.cloud.contract.catalog.SkuSnapshot;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "medicine-catalog-service")
public interface CatalogClient {
    @GetMapping("/internal/catalog/skus/{skuId}")
    SkuSnapshot sku(@PathVariable("skuId") Long skuId);
}

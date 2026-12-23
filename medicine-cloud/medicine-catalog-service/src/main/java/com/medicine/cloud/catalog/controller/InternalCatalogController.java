package com.medicine.cloud.catalog.controller;

import com.medicine.cloud.catalog.service.CatalogService;
import com.medicine.cloud.catalog.vo.AiDrugDetailView;
import com.medicine.cloud.catalog.vo.AiDrugSearchRecord;
import com.medicine.cloud.catalog.vo.AiDrugSearchRequest;
import com.medicine.cloud.catalog.vo.AiDrugSearchResponse;
import com.medicine.cloud.catalog.vo.AiDrugSkuView;
import com.medicine.cloud.catalog.vo.CatalogStatsView;
import com.medicine.cloud.catalog.vo.DrugDetailView;
import com.medicine.cloud.catalog.vo.DrugSkuView;
import com.medicine.cloud.catalog.vo.DrugSpuView;
import com.medicine.cloud.contract.catalog.SkuSnapshot;
import com.medicine.cloud.contract.catalog.AiCandidateBatch;
import com.medicine.cloud.common.exception.BusinessException;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

@RestController
public class InternalCatalogController {
    private final CatalogService catalogService;

    public InternalCatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/internal/catalog/skus/{skuId}")
    public SkuSnapshot sku(@PathVariable Long skuId) {
        return catalogService.sku(skuId);
    }

    @PostMapping("/internal/catalog/skus/snapshots")
    public List<SkuSnapshot> skus(@RequestBody List<Long> skuIds) {
        return catalogService.skus(skuIds);
    }

    @PostMapping("/api/internal/ai/tools/drugs/search")
    public AiDrugSearchResponse aiSearch(@Valid @RequestBody AiDrugSearchRequest request) {
        int limit = request.getLimit() == null ? 5 : request.getLimit();
        LinkedHashMap<Long, AiDrugSearchRecord> records = new LinkedHashMap<Long, AiDrugSearchRecord>();
        for (String term : request.getTerms()) {
            for (DrugSpuView row : catalogService.aiSearch(term.trim(), limit)) {
                if (!records.containsKey(row.getId())) {
                    records.put(row.getId(), toSearchRecord(row));
                }
                if (records.size() >= limit) break;
            }
            if (records.size() >= limit) break;
        }

        AiDrugSearchResponse response = new AiDrugSearchResponse();
        response.setAvailable(true);
        response.setRecords(new ArrayList<AiDrugSearchRecord>(records.values()));
        return response;
    }

    @GetMapping("/api/internal/ai/tools/drugs/{spuId}")
    public AiDrugDetailView aiDetail(@PathVariable Long spuId) {
        return toDetail(requireOtc(spuId).getSpu());
    }

    @GetMapping("/api/internal/ai/tools/drugs/{spuId}/skus")
    public List<AiDrugSkuView> aiSkus(@PathVariable Long spuId) {
        DrugDetailView detail = requireOtc(spuId);
        List<AiDrugSkuView> result = new ArrayList<AiDrugSkuView>();
        for (DrugSkuView sku : detail.getSkus()) result.add(toSku(sku));
        return result;
    }

    private DrugDetailView requireOtc(Long spuId) {
        DrugDetailView detail = catalogService.detail(spuId);
        if (!CatalogService.isOtc(detail.getSpu().getOtcType())) {
            throw new BusinessException("DRUG_NOT_FOUND", "未找到对应的在售 OTC 商品");
        }
        return detail;
    }

    @PostMapping("/internal/catalog/ai/candidates/verify")
    public List<AiCandidateBatch.Check> verify(@Valid @RequestBody AiCandidateBatch batch) {
        List<AiCandidateBatch.Check> checks = new ArrayList<AiCandidateBatch.Check>();
        for (AiCandidateBatch.Item item : batch.items) checks.add(catalogService.verifyCandidate(item));
        return checks;
    }

    @GetMapping("/internal/catalog/stats")
    public CatalogStatsView stats() {
        return catalogService.stats();
    }

    private static AiDrugSearchRecord toSearchRecord(DrugSpuView source) {
        AiDrugSearchRecord target = new AiDrugSearchRecord();
        target.setSpuId(source.getId());
        target.setGenericName(source.getGenericName());
        target.setTradeName(source.getTradeName());
        target.setBrandName(source.getBrandName());
        target.setManufacturer(source.getManufacturer());
        target.setOtcType(source.getOtcType());
        target.setDosageForm(source.getDosageForm());
        target.setActiveIngredients(source.getActiveIngredients());
        target.setIndications(source.getIndications());
        target.setHasAvailableSku(Boolean.TRUE.equals(source.getInStock()));
        return target;
    }

    private static AiDrugDetailView toDetail(DrugSpuView source) {
        AiDrugDetailView target = new AiDrugDetailView();
        target.setSpuId(source.getId());
        target.setGenericName(source.getGenericName());
        target.setTradeName(source.getTradeName());
        target.setBrandName(source.getBrandName());
        target.setApprovalNumber(source.getApprovalNumber());
        target.setManufacturer(source.getManufacturer());
        target.setOtcType(source.getOtcType());
        target.setDosageForm(source.getDosageForm());
        target.setActiveIngredients(source.getActiveIngredients());
        target.setIndications(source.getIndications());
        target.setContraindications(source.getContraindications());
        target.setDosage(source.getDosage());
        target.setAdverseReactions(source.getAdverseReactions());
        target.setInteractions(source.getInteractions());
        target.setPrecautions(source.getPrecautions());
        target.setSpecialPopulations(source.getSpecialPopulations());
        target.setStorageCondition(source.getStorageCondition());
        return target;
    }

    private static AiDrugSkuView toSku(DrugSkuView source) {
        AiDrugSkuView target = new AiDrugSkuView();
        target.setSkuId(source.getId());
        target.setSpuId(source.getSpuId());
        target.setSpecification(source.getSpecification());
        target.setPackageUnit(source.getPackageUnit());
        target.setSalePrice(source.getSalePrice());
        target.setMarketPrice(source.getMarketPrice());
        target.setAvailableStock(source.getAvailableStock());
        target.setMinPurchaseQuantity(source.getMinPurchaseQuantity());
        target.setMaxPurchaseQuantity(source.getMaxPurchaseQuantity());
        target.setInStock(Boolean.TRUE.equals(source.getInStock()));
        target.setInventoryUnavailable(Boolean.TRUE.equals(source.getInventoryUnavailable()));
        return target;
    }
}

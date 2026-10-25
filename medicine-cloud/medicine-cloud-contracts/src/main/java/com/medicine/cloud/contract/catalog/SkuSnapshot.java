package com.medicine.cloud.contract.catalog;

import java.math.BigDecimal;

public class SkuSnapshot {
    private Long skuId;
    private Long spuId;
    private String skuCode;
    private String drugName;
    private String genericName;
    private String specification;
    private String packageUnit;
    private String coverImageUrl;
    private BigDecimal salePrice;
    private Integer minPurchaseQuantity;
    private Integer maxPurchaseQuantity;
    private boolean saleable;

    public SkuSnapshot() {
    }

    public Long getSkuId() { return skuId; }
    public void setSkuId(Long skuId) { this.skuId = skuId; }
    public Long getSpuId() { return spuId; }
    public void setSpuId(Long spuId) { this.spuId = spuId; }
    public String getSkuCode() { return skuCode; }
    public void setSkuCode(String skuCode) { this.skuCode = skuCode; }
    public String getDrugName() { return drugName; }
    public void setDrugName(String drugName) { this.drugName = drugName; }
    public String getGenericName() { return genericName; }
    public void setGenericName(String genericName) { this.genericName = genericName; }
    public String getSpecification() { return specification; }
    public void setSpecification(String specification) { this.specification = specification; }
    public String getPackageUnit() { return packageUnit; }
    public void setPackageUnit(String packageUnit) { this.packageUnit = packageUnit; }
    public String getCoverImageUrl() { return coverImageUrl; }
    public void setCoverImageUrl(String coverImageUrl) { this.coverImageUrl = coverImageUrl; }
    public BigDecimal getSalePrice() { return salePrice; }
    public void setSalePrice(BigDecimal salePrice) { this.salePrice = salePrice; }
    public Integer getMinPurchaseQuantity() { return minPurchaseQuantity; }
    public void setMinPurchaseQuantity(Integer minPurchaseQuantity) { this.minPurchaseQuantity = minPurchaseQuantity; }
    public Integer getMaxPurchaseQuantity() { return maxPurchaseQuantity; }
    public void setMaxPurchaseQuantity(Integer maxPurchaseQuantity) { this.maxPurchaseQuantity = maxPurchaseQuantity; }
    public boolean isSaleable() { return saleable; }
    public void setSaleable(boolean saleable) { this.saleable = saleable; }
}

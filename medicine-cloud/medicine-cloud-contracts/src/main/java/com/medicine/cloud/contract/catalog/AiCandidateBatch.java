package com.medicine.cloud.contract.catalog;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import javax.validation.constraints.Size;
import java.util.List;

/** AI 内部只读复核。客户端仅能提交商品和规格 ID。 */
public class AiCandidateBatch {
    @NotNull @Size(min = 1, max = 3) @Valid
    public List<@NotNull Item> items;

    public List<Item> getItems() { return items; }

    public static class Item {
        @NotNull @Positive public Long spuId;
        @NotNull @Positive public Long skuId;

        public Long getSpuId() { return spuId; }
        public Long getSkuId() { return skuId; }

        public Item() { }
        public Item(Long spuId, Long skuId) {
            this.spuId = spuId;
            this.skuId = skuId;
        }
    }

    public enum Status {
        OK, NOT_ELIGIBLE, OUT_OF_STOCK, INVENTORY_UNAVAILABLE
    }

    public static class Check {
        public Long spuId;
        public Long skuId;
        public Status status;
        public String name;
        public String specification;

        public Check() { }
        public Check(Item item, Status status) {
            this.spuId = item.spuId;
            this.skuId = item.skuId;
            this.status = status;
        }
    }
}

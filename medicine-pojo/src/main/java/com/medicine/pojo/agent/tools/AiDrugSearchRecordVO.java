package com.medicine.pojo.agent.tools;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Builder;
import lombok.Data;

/**
 * 返回给 Python Agent 的药品搜索摘要。
 *
 * 这里只提供 Agent 判断所需的数据，
 * 不返回数据库 Entity 和图片二进制。
 */
@Data
@Builder
public class AiDrugSearchRecordVO {

    private Long spuId;

    private String genericName;

    private String tradeName;

    private String brandName;

    private String manufacturer;

    private String otcType;

    private String dosageForm;

    private JsonNode activeIngredients;

    private String indications;

    /**
     * 当前是否至少存在一个启用且有库存的 SKU。
     */
    private Boolean hasAvailableSku;
}

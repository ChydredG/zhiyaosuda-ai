package com.medicine.pojo.agent.tools;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Size;
import java.util.List;

/**
 * Python Agent 搜索 OTC 药品时提交的内部请求。
 */
@Data
public class AiDrugSearchRequest {

    /**
     * 药品名称、成分、症状词或分类关键词。
     * 第一版最多接收 5 个词。
     */
    @NotEmpty(message = "搜索词不能为空")
    @Size(max = 5, message = "搜索词不能超过 5 个")
    private List<String> terms;

    /**
     * 最多返回多少个候选。
     */
    @Min(value = 1, message = "limit 不能小于 1")
    @Max(value = 10, message = "limit 不能大于 10")
    private Integer limit = 5;
}

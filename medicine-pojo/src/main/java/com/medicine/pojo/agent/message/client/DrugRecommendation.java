package com.medicine.pojo.agent.message.client;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Agent 返回的一条药品候选推荐。
 * 这里只保存数据库 ID 和推荐解释，药品名称、价格、库存等事实由 Java 重新查询。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DrugRecommendation {

    /** 候选药品 SPU 主键，对应药品的通用信息。 */
    private Long spuId;

    /** 可选的候选 SKU 主键，对应具体规格；Agent 未确定规格时可以为空。 */
    private Long skuId;

    /** 为什么当前候选可能符合用户需求。 */
    private String reason;

    /** 与该候选相关的用药注意事项和风险提醒。 */
    private List<String> warnings;
}

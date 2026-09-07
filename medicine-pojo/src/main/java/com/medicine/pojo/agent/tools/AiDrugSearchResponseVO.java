package com.medicine.pojo.agent.tools;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 内部药品搜索接口的成功响应。
 */
@Data
@Builder
public class AiDrugSearchResponseVO {

    /**
     * 工具是否正常可用。
     *
     * true 不代表一定搜索到了药品；
     * 正常搜索但没有结果时，available 仍然是 true。
     */
    private Boolean available;

    private List<AiDrugSearchRecordVO> records;
}

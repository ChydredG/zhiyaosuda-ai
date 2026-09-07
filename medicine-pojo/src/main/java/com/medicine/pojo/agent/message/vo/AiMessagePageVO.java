package com.medicine.pojo.agent.message.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 用户端历史消息游标分页结果。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiMessagePageVO {
    /** 按时间正序排列的本页历史消息。 */
    private List<AiMessageVO> records;

    /** 是否还有更早的消息。 */
    private Boolean hasMore;

    /** 下一次读取更早消息时使用的 beforeId。 */
    private Long nextBeforeId;
}

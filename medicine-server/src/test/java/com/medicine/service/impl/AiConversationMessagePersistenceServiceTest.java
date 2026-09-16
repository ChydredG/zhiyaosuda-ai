package com.medicine.service.impl;

import com.medicine.common.exception.BusinessException;
import com.medicine.common.utils.JsonUtils;
import com.medicine.mapper.AiConversationMapper;
import com.medicine.pojo.agent.message.client.AgentReply;
import com.medicine.pojo.agent.message.client.AgentRunResponse;
import com.medicine.pojo.agent.message.entity.AiMessage;
import com.medicine.service.AiMessageService;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiConversationMessagePersistenceServiceTest {

    @BeforeAll
    static void initializeMybatisTableMetadata() {
        // 单元测试没有启动完整 MyBatis 容器，需要手动初始化 Lambda Wrapper 使用的表元数据。
        MybatisConfiguration configuration = new MybatisConfiguration();
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(configuration, "test"),
                com.medicine.pojo.agent.message.entity.AiConversation.class
        );
    }

    @Mock
    private AiMessageService aiMessageService;

    @Mock
    private AiConversationMapper aiConversationMapper;

    @Mock
    private JsonUtils jsonUtils;

    private AiConversationMessagePersistenceService service;

    @BeforeEach
    void setUp() {
        service = new AiConversationMessagePersistenceService(
                aiMessageService,
                aiConversationMapper,
                jsonUtils
        );
    }

    @Test
    void shouldSaveUserAndAssistantAfterAgentSucceeds() {
        AgentRunResponse response = response();
        when(aiMessageService.save(any(AiMessage.class))).thenReturn(true);
        when(aiConversationMapper.update(isNull(), any())).thenReturn(1);

        AiMessage assistant = service.saveCompletedRound(
                7L, 12L, "request-1", "感冒灵有哪些规格？", true, response, "感冒灵规格咨询"
        );

        ArgumentCaptor<AiMessage> messageCaptor = ArgumentCaptor.forClass(AiMessage.class);
        verify(aiMessageService, times(2)).save(messageCaptor.capture());
        assertEquals("USER", messageCaptor.getAllValues().get(0).getRole());
        assertEquals("ASSISTANT", messageCaptor.getAllValues().get(1).getRole());
        assertEquals("ASSISTANT", assistant.getRole());
        verify(aiConversationMapper).update(isNull(), any());
    }

    @Test
    void shouldOnlyAppendAssistantForLegacyOrphanUserMessage() {
        when(aiMessageService.save(any(AiMessage.class))).thenReturn(true);
        when(aiConversationMapper.update(isNull(), any())).thenReturn(1);

        service.saveCompletedRound(
                7L, 12L, "request-1", "感冒灵有哪些规格？", false, response(), null
        );

        ArgumentCaptor<AiMessage> messageCaptor = ArgumentCaptor.forClass(AiMessage.class);
        verify(aiMessageService).save(messageCaptor.capture());
        assertEquals("ASSISTANT", messageCaptor.getValue().getRole());
    }

    @Test
    void shouldStopBeforeConversationUpdateWhenMessageSaveFails() {
        when(aiMessageService.save(any(AiMessage.class))).thenReturn(false);

        assertThrows(
                BusinessException.class,
                () -> service.saveCompletedRound(
                        7L, 12L, "request-1", "感冒灵有哪些规格？", true, response(), "感冒灵规格咨询"
                )
        );

        verify(aiConversationMapper, never()).update(isNull(), any());
    }

    private AgentRunResponse response() {
        AgentReply reply = new AgentReply();
        reply.setIntent("SPECIFICATION_COMPARE");
        reply.setRiskLevel("SELF_CARE");
        reply.setAnswer("查询成功");
        reply.setConversationTitle("感冒灵规格咨询");
        reply.setMissingQuestions(Collections.emptyList());
        reply.setRecommendations(Collections.emptyList());
        reply.setNeedHumanHandoff(false);
        reply.setDisclaimer("仅供参考");
        reply.setPromptVersion("test-v1");

        AgentRunResponse response = new AgentRunResponse();
        response.setRequestId("request-1");
        response.setConversationId(12L);
        response.setMode("deepseek");
        response.setResult(reply);
        return response;
    }
}

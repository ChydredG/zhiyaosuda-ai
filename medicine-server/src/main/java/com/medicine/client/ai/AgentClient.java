package com.medicine.client.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.medicine.common.exception.BusinessException;
import com.medicine.common.properties.InternalTokenProperties;
import com.medicine.common.utils.JsonUtils;
import com.medicine.pojo.agent.message.client.AgentRunRequest;
import com.medicine.pojo.agent.message.client.AgentRunResponse;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.util.EntityUtils;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;


/**
 * 包装http请求客户端
 */
@Component
public class AgentClient {

    private final CloseableHttpClient httpClient;
    private final InternalTokenProperties internalTokenProperties;
    private final JsonUtils jsonUtils;

    public AgentClient(CloseableHttpClient httpClient,
                       InternalTokenProperties internalTokenProperties,
                       JsonUtils jsonUtils) {
        this.httpClient = httpClient;
        this.internalTokenProperties = internalTokenProperties;
        this.jsonUtils = jsonUtils;
    }

    public AgentRunResponse run(AgentRunRequest agentRunRequest){

        HttpPost httpPost = new HttpPost(internalTokenProperties.getBaseUrl());

        try{
            StringEntity requestEntity = new StringEntity(
                    jsonUtils.objToJson(agentRunRequest),
                    ContentType.APPLICATION_JSON
            );

            httpPost.setHeader("X-Internal-Token", internalTokenProperties.getServiceToken());
            httpPost.setHeader("Content-Type", "application/json; charset=UTF-8");
            httpPost.setEntity(requestEntity);
            // 响应体依赖底层连接，必须读取完成后才能关闭 response。
            // try-with-resources 会在正常结束或发生异常时自动归还连接。
            try (CloseableHttpResponse response = httpClient.execute(httpPost)) {
                int statusCode = response.getStatusLine().getStatusCode();

                if (response.getEntity() == null) {
                    throw new BusinessException(
                            "AI_RESPONSE_INVALID",
                            "AI 服务未返回响应内容"
                    );
                }

                String responseBody = EntityUtils.toString(
                        response.getEntity(),
                        StandardCharsets.UTF_8
                );

                if (statusCode < 200 || statusCode >= 300) {
                    throw new BusinessException(
                            "AI_AGENT_UNAVAILABLE",
                            "AI 服务暂时不可用"
                    );
                }

                return jsonUtils.jsonToObj(
                        responseBody,
                        AgentRunResponse.class
                );
            }

        } catch (JsonProcessingException e) {
            throw new BusinessException(
                    "AI_RESPONSE_INVALID",
                    "AI 服务返回的数据格式不正确"
            );

        } catch (IOException e) {
            throw new BusinessException(
                    "AI_AGENT_UNAVAILABLE",
                    "暂时无法连接 AI 服务"
            );
        }

    }
}

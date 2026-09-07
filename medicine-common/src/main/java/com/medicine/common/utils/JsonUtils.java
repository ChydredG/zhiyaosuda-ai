package com.medicine.common.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

/**
 * 项目统一的 JSON 转换工具。
 * 复用 Spring Boot 配置好的 ObjectMapper，保证整个项目的 JSON 规则一致。
 */
@Component
public class JsonUtils {

    private final ObjectMapper objectMapper;

    public JsonUtils(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /** 将 Java 对象序列化为 JSON 字符串。 */
    public String objToJson(Object obj) throws JsonProcessingException {
        if (obj == null) {
            return null;
        }
        return objectMapper.writeValueAsString(obj);
    }

    /** 将 JSON 字符串反序列化为指定的 Java 类型。 */
    public <T> T jsonToObj(String jsonBody, Class<T> clazz)
            throws JsonProcessingException {
        if (jsonBody == null || jsonBody.isEmpty()) {
            return null;
        }
        return objectMapper.readValue(jsonBody, clazz);
    }

    /** 将 Java 对象转换为可直接写入数据库 JSON 字段的树形节点。 */
    public JsonNode objToJsonNode(Object obj){
        return objectMapper.valueToTree(obj);
    }
}

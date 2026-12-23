package com.medicine.cloud.aichat.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AgentClientStreamContractTest {
    @Test
    void readsNamedSseEventsAndJsonPayloads() throws Exception {
        String body = "event: phase\n"
                + "data: {\"message\":\"正在搜索平台药品…\"}\n\n"
                + "event: delta\n"
                + "data: {\"text\":\"布洛芬\"}\n\n"
                + "event: result\n"
                + "data: {\"requestId\":\"request-1\",\"conversationId\":9}\n\n";
        List<String> events = new ArrayList<String>();
        List<Map<String, Object>> payloads = new ArrayList<Map<String, Object>>();

        AgentClient.readEvents(new BufferedReader(new StringReader(body)), new ObjectMapper(),
                (event, data) -> {
                    events.add(event);
                    payloads.add(data);
                });

        assertEquals(java.util.Arrays.asList("phase", "delta", "result"), events);
        assertEquals("布洛芬", payloads.get(1).get("text"));
        assertEquals(9, ((Number) payloads.get(2).get("conversationId")).intValue());
    }
}

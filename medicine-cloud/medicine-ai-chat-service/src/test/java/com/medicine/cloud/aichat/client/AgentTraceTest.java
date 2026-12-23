package com.medicine.cloud.aichat.client;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class AgentTraceTest {
    @Test
    void a18ServletLogDoesNotRecordIdentifiersOrRequestBodies() throws Exception {
        org.springframework.mock.web.MockHttpServletRequest request =
                new org.springframework.mock.web.MockHttpServletRequest("POST",
                        "/api/user/agent/conversations/TEST_PERSON/messages");
        request.addHeader("X-Request-Id","TEST_PRIVATE_TEXT");
        request.addHeader("Authorization","TEST_INTERNAL_TOKEN");
        request.setContent("TEST_PRIVATE_TEXT".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        org.springframework.mock.web.MockHttpServletResponse response = new org.springframework.mock.web.MockHttpServletResponse();
        Logger logger = (Logger)LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        ListAppender<ILoggingEvent> captured = new ListAppender<>();
        captured.start();
        logger.addAppender(captured);
        try {
            new com.medicine.cloud.common.observability.RequestIdFilter().doFilter(request,response,(req,res) -> {
                assertTrue(org.slf4j.MDC.get("requestId").matches("[a-f0-9]{32}"));
                new com.medicine.cloud.common.exception.GlobalExceptionHandler()
                        .unexpected(new IllegalStateException("TEST_PRIVATE_TEXT"),request);
            });
            assertTrue(captured.list.stream().anyMatch(e -> e.getFormattedMessage().contains("path=AI")));
            for (ILoggingEvent event : captured.list) {
                assertFalse(event.getFormattedMessage().contains("TEST_"));
                assertNull(event.getThrowableProxy());
            }
        } finally {
            logger.detachAppender(captured);
        }
    }

    @Test
    void a18BothTransportsUseOpaqueTraceIndependentOfBodyAndToken() {
        RestTemplate http = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(http).build();
        List<String> ids = new ArrayList<>();
        server.expect(req -> ids.add(req.getHeaders().getFirst("X-AI-Trace-Id")))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        server.expect(req -> ids.add(req.getHeaders().getFirst("X-AI-Trace-Id")))
                .andRespond(withSuccess("event: done\ndata: {}\n\n", MediaType.TEXT_EVENT_STREAM));
        AgentClient client = new AgentClient(http, new ObjectMapper(), "http://agent.test/runs", "TEST_INTERNAL_TOKEN");
        Map<String, Object> request = new HashMap<>();
        request.put("requestId", "TEST_PERSON");
        request.put("message", "TEST_PRIVATE_TEXT");
        Logger logger = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        ListAppender<ILoggingEvent> captured = new ListAppender<>();
        captured.start();
        logger.addAppender(captured);
        try {
            client.run(request);
            client.stream(request, (event, data) -> {});
            server.verify();
            assertEquals(2, new HashSet<>(ids).size());
            for (ILoggingEvent event : captured.list) {
                assertFalse(event.getFormattedMessage().contains("TEST_"));
            }
            for (String id : ids) {
                assertTrue(id.matches("[a-f0-9]{32}"));
                assertTrue(captured.list.stream().anyMatch(event ->
                        ("agent_round trace=" + id).equals(event.getFormattedMessage())));
            }
        } finally {
            logger.detachAppender(captured);
            captured.stop();
        }
    }
}

package com.medicine.cloud.aichat.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.medicine.cloud.contract.catalog.AiCandidateBatch.*;
import java.util.stream.Collectors;
import com.medicine.cloud.aichat.client.AgentClient;
import com.medicine.cloud.aichat.client.CandidateVerifier;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 由 Python 的 tests.route_contract 显式启动。仅连接同机临时假模型服务。 */
public final class RouteContractReplay {
    public static void main(String[] args) throws Exception {
        ObjectMapper json = new ObjectMapper();
        AgentClient client = new AgentClient(new RestTemplate(), json,
                "http://127.0.0.1:" + Integer.parseInt(args[0]) + "/internal/agent/runs", "TEST_INTERNAL_TOKEN");
        CandidateVerifier catalog = mock(CandidateVerifier.class);
        ReplyPolicy policy = new ReplyPolicy(catalog, json, new ServiceEntries(true,
                "https://support.example.test/chat", "https://pharmacy.example.test/entry", ""));
        List<Map<String, Object>> rows = json.readValue(System.in,
                new TypeReference<List<Map<String, Object>>>() {});
        assertEquals(37, rows.size());
        List<Long> elapsed = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            String id = (String) row.get("requestId");
            Map<String, Object> sync = client.run(row);
            AtomicReference<Map<String, Object>> stream = new AtomicReference<>();
            long start = System.nanoTime();
            client.stream(row, (event, payload) -> {
                assertTrue(Arrays.asList("start", "phase", "result", "done").contains(event));
                if ("result".equals(event)) assertTrue(stream.compareAndSet(null, payload));
            });
            assertEquals(sync, stream.get(), id);
            ReplyPolicy.VerifiedReply verified = policy.verify(sync, id, 13L);
            Map<String, Object> view = policy.present(verified.result, verified.status);
            elapsed.add(System.nanoTime() - start);
            boolean blocked = "R39".equals(id) || "R40".equals(id);
            assertEquals(blocked, view.get("needHumanHandoff"), id);
            assertEquals(Collections.emptyList(), view.get("recommendations"), id);
            assertFalse(view.toString().contains("已接通") || view.toString().contains("已接入"), id);
            String target = json.valueToTree(view).at("/serviceAction/target").asText();
            switch (id) {
                case "R05": case "R06": case "R07": case "R08": case "R09":
                    assertEquals("LEAFLET",verified.result.get("entryCodeV1"));
                    assertEquals("商品甲",ReferenceService.parse("LEAFLET",(String)row.get("message"),null).product);
                    break;
                case "R15": case "R19": case "R22": assertEquals("ORDERS", target); break;
                case "R20": case "R34": assertEquals("SUPPORT", target); break;
                case "R30": assertEquals("CHOOSE", json.valueToTree(view).at("/serviceAction/kind").asText()); break;
                case "R31": case "R32":
                    assertEquals("CLINICIAN", target);
                    assertFalse(json.valueToTree(view).at("/serviceAction/available").asBoolean(true));
                    break;
                case "R11": assertEquals("PHARMACIST", target); break;
                case "R42": assertEquals("NO_MATCH", verified.status); break;
                case "A14": assertEquals("CART", target); break;
                default: break;
            }
        }
        verifyNoInteractions(catalog);
        when(catalog.verify(anyList())).thenAnswer(call ->
            call.<List<Item>>getArgument(0).stream().map(item -> {
                Check fact = new Check(item, Status.OK);
                fact.name = item.spuId == 11L ? "商品甲" : "商品乙";
                fact.specification = "规格" + item.skuId;
                return fact;
            }).collect(Collectors.toList()));
        replayContext(json, client, policy, false);
        replayContext(json, client, policy, true);
        replayLeaflet(json, client, policy, false);
        replayLeaflet(json, client, policy, true);
        replayTasks(json, client, policy);
        replayStop(client);
        Collections.sort(elapsed);
        long p95 = elapsed.get((int) Math.ceil(elapsed.size() * 0.95) - 1);
        System.out.println("REPLAY_OK legacy=" + rows.size() + " context=4x2 tasks=4x2 leaflet=2x2 resume=4 stop=1 sse_through_policy_p95_ms=" + p95 / 1_000_000.0);
    }

    private static void replayLeaflet(ObjectMapper json, AgentClient client, ReplyPolicy policy, boolean stream) {
        ConversationMemory memory = new ConversationMemory(json);
        String previous = null;
        String[] questions = {"只看商品甲说明书的用法原文。","那商品甲这部分怎么写的？"};
        for (int i=0;i<questions.length;i++) {
            String id = "leaflet-" + i;
            ObjectNode state = memory.prepare(previous,2*i,questions[i]);
            Map<String,Object> row = new LinkedHashMap<>();
            row.put("requestId",id);
            row.put("conversationId",13);
            row.put("message",questions[i]);
            row.put("conversationState",state);
            row.put("recentMessages",Collections.emptyList());
            AtomicReference<Map<String,Object>> result = new AtomicReference<>();
            if (stream) client.stream(row,(event,data) -> {
                if ("result".equals(event)) assertTrue(result.compareAndSet(null,data));
            });
            else result.set(client.run(row));
            ReplyPolicy.VerifiedReply reply = policy.verify(result.get(),id,13L);
            assertEquals("LEAFLET",reply.result.get("entryCodeV1"));
            assertEquals("DIRECTIONS",ReferenceService.parse("LEAFLET",questions[i],state).section);
            previous = memory.accept(result.get(),reply,state,questions[i],2*i+1);
            assertNotNull(previous);
        }
    }

    private static void replayTasks(ObjectMapper json, AgentClient client, ReplyPolicy policy) {
        String[] questions = {"商品封口已经破损，我要退款。", "我妈能用商品乙吗？另外还有库存吗？",
                "你们能查出商品甲适不适合我吗？顺便帮我看下退款。", "我付完钱订单还显示待支付，这笔钱会退吗？"};
        for (int i = 0; i < questions.length; i++) {
            String id = "task-" + i;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("requestId", id);
            row.put("conversationId", 13);
            row.put("message", questions[i]);
            row.put("taskMode", "DETECT");
            Map<String,Object> sync = client.run(row);
            AtomicReference<Map<String,Object>> stream = new AtomicReference<>();
            client.stream(row, (event,data) -> {
                if ("result".equals(event)) assertTrue(stream.compareAndSet(null, data));
            });
            assertEquals(sync, stream.get());
            ReplyPolicy.VerifiedReply reply = policy.verify(sync, id, 13L);
            assertEquals(i == 0 || i == 3 ? "SUPPORT" : "PHARMACIST", reply.result.get("entryCodeV1"));
            PendingTasks tasks = new PendingTasks();
            tasks.afterReply(json, sync, reply, null);
            assertEquals(1, tasks.views().size());
            String taskId = tasks.views().get(0).getId();
            assertEquals(i == 1 ? "查询库存" : "退款咨询", tasks.views().get(0).getLabel());
            row.put("requestId", "resume-" + i);
            row.put("taskMode", "RESUME");
            row.put("message", tasks.question(taskId));
            Map<String, Object> resumed = client.run(row);
            ReplyPolicy.VerifiedReply next = policy.verify(resumed, "resume-" + i, 13L);
            assertEquals(i == 1 ? "ASK_PRODUCT" : "ORDERS", next.result.get("entryCodeV1"));
            tasks.afterReply(json, resumed, next, taskId);
            assertTrue(tasks.views().isEmpty());
        }
    }

    private static void replayStop(AgentClient client) {
        Map<String, Object> row = new LinkedHashMap<>();
        String key = UUID.randomUUID().toString().replace("-", "");
        row.put("requestId", "stop");
        row.put("conversationId", 13);
        row.put("message", "查商品甲库存 TEST_CANCEL");
        row.put("executionId", key);
        List<String> events = new ArrayList<>();
        assertThrows(com.medicine.cloud.common.exception.BusinessException.class,
                () -> client.stream(row, (event, payload) -> {
                    events.add(event);
                    if ("phase".equals(event)) assertTrue(client.cancel(key));
                }));
        assertEquals(Arrays.asList("start", "phase"), events);
    }

    private static void replayContext(ObjectMapper json, AgentClient client, ReplyPolicy policy, boolean stream) {
        ConversationMemory memory = new ConversationMemory(json);
        String previous = null;
        String[] messages = {"查一下商品甲", "它还有别的规格吗？", "它有什么规格", "换个人问，查商品乙"};
        for (int i = 0; i < messages.length; i++) {
            String id = "multi-" + i;
            ObjectNode state = memory.prepare(previous, 2 * i, messages[i]);
            if (i == 3) assertEquals("EMPTY", state.get("topic").asText());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("requestId", id);
            row.put("conversationId", 13);
            row.put("message", messages[i]);
            row.put("conversationState", state);
            Map<String, String> history = new HashMap<>();
            history.put("role", "user");
            history.put("content", "TEST_PERSON TEST_PRIVATE_TEXT");
            row.put("recentMessages", Collections.singletonList(history));
            AtomicReference<Map<String, Object>> result = new AtomicReference<>();
            if (stream) {
                client.stream(row, (event, data) -> {
                    if ("result".equals(event)) assertTrue(result.compareAndSet(null, data));
                });
            } else {
                result.set(client.run(row));
            }
            ReplyPolicy.VerifiedReply verified = policy.verify(result.get(), id, 13L);
            assertEquals("VERIFIED", verified.status);
            assertEquals(i == 3 ? 22L : 11L, verified.verifiedProducts.get(0).spuId.longValue());
            if (i == 1) assertEquals(102L, verified.verifiedProducts.get(0).skuId.longValue());
            previous = memory.accept(result.get(), verified, state, messages[i], 2 * i + 1);
            assertNotNull(previous);
            String body = policy.present(verified.result, verified.status).toString();
            assertFalse(body.contains("sourceRound") || body.contains("stateUpdate") || body.contains("TEST_PERSON"));
            if (i == 3) assertFalse(body.contains("商品甲") || body.contains("101"));
        }
    }
}

package com.medicine.cloud.aichat.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.spring.MybatisSqlSessionFactoryBean;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medicine.cloud.aichat.client.AgentClient;
import com.medicine.cloud.aichat.client.PlatformReads;
import com.medicine.cloud.aichat.dto.ReceptionCommand;
import org.springframework.transaction.support.TransactionTemplate;
import com.medicine.cloud.aichat.client.CandidateVerifier;
import com.medicine.cloud.aichat.entity.AiConversationEntity;
import com.medicine.cloud.aichat.mapper.AiConversationMapper;
import com.medicine.cloud.aichat.mapper.AiMessageMapper;
import com.medicine.cloud.aichat.vo.SendMessageView;
import com.medicine.cloud.common.exception.BusinessException;
import com.medicine.cloud.contract.catalog.AiCandidateBatch.*;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.*;
import java.util.concurrent.*;
import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 必须显式指定本地隔离库端口与测试账号密码。完全不读取应用数据库配置。 */
@EnabledIfEnvironmentVariable(named = "AI_TEST_MYSQL_PORT", matches = "[0-9]+")
class AiRoundMysqlTest {
    private static JdbcTemplate jdbc;
    private static AiConversationMapper sessions;
    private static AiMessageMapper messages;
    private static AiMessagePersistenceService persistence;
    private static final ObjectMapper JSON = new ObjectMapper().findAndRegisterModules();
    private final AgentClient agent = mock(AgentClient.class);
    private Long id;
    private AiConversationService service;
    private final CandidateVerifier verifier = mock(CandidateVerifier.class);

    @Test
    @SuppressWarnings("unchecked")
    void a16OrderSelectionNeverEntersSyncStreamHistoryOrReplay() {
        PlatformReads reads = mock(PlatformReads.class);
        when(reads.orders(7L,42L)).thenThrow(new BusinessException("ORDER_UNAVAILABLE","无可用摘要"));
        com.medicine.cloud.aichat.controller.ReceptionController controller =
                new com.medicine.cloud.aichat.controller.ReceptionController(null,reads,sessions,true);
        ServiceEntries entries = new ServiceEntries(true,"","","",true);
        AiConversationService chat = new AiConversationService(sessions,messages,agent,persistence,JSON,
                new ReplyPolicy(verifier, JSON, entries));
        java.util.function.Function<Map<String,Object>, Map<String,Object>> model = request -> {
            inputs.add(request);
            String key = (String) request.get("requestId");
            String code = key.equals("R38") ? "ASK_ORDER" : key.equals("R41") ? "ASK_REFUND" : "ORDERS";
            boolean ask = code.startsWith("ASK");
            Map<String,Object> raw = response(key);
            raw.put("mode","deepseek");
            raw.put("decision",ask ? "ASK" : "INFO");
            Map<String,Object> route = new LinkedHashMap<>();
            route.put("version",1);
            route.put("code",code);
            raw.put("routing",route);
            Map<String,Object> reply = (Map<String,Object>)raw.get("result");
            reply.put("intent",ask ? "OUT_OF_SCOPE" : "ORDER_OR_CART_HELP");
            if (ask) reply.put("missingQuestions",Collections.singletonList("ask"));
            return raw;
        };
        when(agent.run(anyMap())).thenAnswer(call -> model.apply(call.getArgument(0)));
        doAnswer(call -> {
            BiConsumer<String,Map<String,Object>> sink = call.getArgument(1);
            sink.accept("result",model.apply(call.getArgument(0)));
            return null;
        }).when(agent).stream(anyMap(),any());
        for (String key : Arrays.asList("R15","R19","R22","R38","R41")) {
            List<SendMessageView> out = new ArrayList<>();
            if ("R19".equals(key) || "R41".equals(key)) {
                chat.stream(7L,id,key,"查看进度",(name,value) -> {
                    if ("result".equals(name)) out.add((SendMessageView)value);
                });
            } else out.add(chat.send(7L,id,key,"查看进度"));
            assertEquals(1,out.size());
            Object view = out.get(0).getAssistantMessage().getStructuredContent();
            assertEquals("ORDERS",JSON.valueToTree(view).at("/serviceAction/target").asText());
            assertThrows(BusinessException.class,()->controller.orders("7",id,42L));
            assertEquals(view,chat.send(7L,id,key,"查看进度").getAssistantMessage().getStructuredContent());
        }
        assertEquals(5,inputs.size());
        String requestData = JSON.valueToTree(inputs).toString();
        for (String field : Arrays.asList("userId","orderId","orderNo","delivery","refunded","mock-42","receiver"))
            assertFalse(requestData.contains(field));
        assertEquals(5,chat.messages(7L,id,null,20).getRecords().stream().filter(m ->
                "ORDERS".equals(JSON.valueToTree(m.getStructuredContent()).at("/serviceAction/target").asText())).count());
        verify(reads,times(5)).orders(7L,42L);
        verifyNoMoreInteractions(reads);
        verifyNoInteractions(verifier);
    }

    private ReceptionService reception(boolean on) {
        PlatformReads reads = mock(PlatformReads.class);
        when(reads.activeAdmin(anyLong())).thenReturn(true);
        when(reads.activeAdmin(23)).thenReturn(false);
        ReceptionChannels roles = new ReceptionChannels(reads, new ServiceEntries(true,"","",""), true, on,
                "20,21,23", "22", 10);
        return new ReceptionService(jdbc, new TransactionTemplate(new DataSourceTransactionManager(jdbc.getDataSource())),
                sessions, persistence, agent, roles, Runnable::run);
    }

    @Test
    void a18DisplayConfirmationAcceptanceAndClaimAreIndependent() {
        io.micrometer.core.instrument.simple.SimpleMeterRegistry meters =
                new io.micrometer.core.instrument.simple.SimpleMeterRegistry();
        ReceptionService desk = reception(true);
        desk.metrics = new AiMetrics(meters);
        desk.displayed("SUPPORT");
        assertThrows(BusinessException.class, () -> desk.displayed("TEST_PERSON"));
        long ticket = submit(desk);
        assertEquals(ticket,submit(desk));
        assertNull(meters.find("medicine.ai.reception").tag("stage","CLAIMED").counter());
        desk.operate(20,ticket,action("CLAIM",ticket,"claim"));
        desk.operate(20,ticket,action("CLAIM",ticket,"claim"));
        for (String stage : Arrays.asList("DISPLAYED","CONFIRMED","ACCEPTED","CLAIMED"))
            assertEquals(1,meters.get("medicine.ai.reception").tags("stage",stage,"role","SUPPORT").counter().count());
        assertEquals(2,meters.get("medicine.ai.retry").counters().stream().mapToDouble(c -> c.count()).sum());
        meters.getMeters().forEach(m -> assertFalse(m.getId().toString().contains("TEST_")));
    }

    private ReceptionCommand action(String kind, Long ticket, String key) {
        ReceptionCommand cmd = new ReceptionCommand();
        cmd.action = kind;
        cmd.ticketId = ticket;
        cmd.requestId = key;
        if ("SUBMIT".equals(kind)) {
            cmd.target = "SUPPORT";
            cmd.confirmed = true;
            cmd.purpose = "TRADE_HELP";
        }
        return cmd;
    }

    private long submit(ReceptionService desk) {
        return JSON.valueToTree(desk.user(7, id, action("SUBMIT",null,"apply"))).at("/ticket/id").asLong();
    }

    private String state(ReceptionService desk) {
        return JSON.valueToTree(desk.user(7, id, null)).at("/ticket/state").asText();
    }

    @Test
    void h01NoHistoryAndSeparateConsentAndRole() {
        ReceptionService desk = reception(true);
        ReceptionCommand cmd = action("SUBMIT", null, "apply");
        cmd.text = "TEST_PRIVATE_TEXT";
        assertThrows(BusinessException.class, () -> desk.user(7,id,cmd));
        cmd.share = true;
        assertThrows(BusinessException.class, () -> desk.user(7,id,cmd));
        cmd.target = "PHARMACIST";
        assertThrows(BusinessException.class, () -> desk.user(7,id,cmd));
        cmd.purpose = "MEDICATION_HELP";
        cmd.text = "咨询说明书";
        cmd.confirmed = false;
        assertThrows(BusinessException.class, () -> desk.user(7,id,cmd));
        cmd.confirmed = true;
        long t = JSON.valueToTree(desk.user(7,id,cmd)).at("/ticket/id").asLong();
        assertThrows(BusinessException.class, () -> desk.user(8,id,null));
        assertFalse(desk.desk(22).toString().contains("咨询说明书"));
        assertThrows(BusinessException.class, () -> desk.operate(20,t,action("CLAIM",t,"wrong")));
        assertEquals(cmd.text,desk.operate(22,t,action("CLAIM",t,"correct")).get("summary"));
        assertThrows(BusinessException.class, () -> desk.desk(23));
        assertThrows(BusinessException.class, () -> desk.desk(100));
        verifyNoInteractions(agent);
    }

    @Test
    void h02IdempotentSubmissionsAndMessagesAndResume() {
        ReceptionService desk = reception(true);
        long t = submit(desk);
        assertEquals(t, submit(desk));
        assertThrows(BusinessException.class, () -> desk.user(7,id,action("SUBMIT",null,"another")));
        assertThrows(BusinessException.class, () -> service.delete(7L,id));
        assertThrows(BusinessException.class, () -> service.close(7L,id));
        assertEquals("",desk.operate(20,t,action("CLAIM",t,"accept")).get("summary"));
        desk.operate(20,t,action("CLAIM",t,"accept"));
        ReceptionCommand msg = action("MESSAGE", t, "send");
        msg.text = "查询退款";
        desk.user(7,id,msg);
        desk.user(7,id,msg);
        msg.text = "正在查询";
        assertThrows(BusinessException.class, () -> desk.user(7,id,msg));
        assertEquals(2, JSON.valueToTree(desk.operate(20,t,msg)).at("/messages").size());
        assertThrows(BusinessException.class, () -> desk.operate(21,t,msg));
        assertThrows(BusinessException.class, () -> service.send(7L,id,"ai","继续"));
        desk.operate(20,t,action("END",t,"end"));
        assertThrows(BusinessException.class, () -> service.send(7L,id,"ai","继续"));
        desk.user(7,id,action("RESUME",t,"resume"));
        when(agent.run(anyMap())).thenAnswer(call -> {
            assertFalse(call.getArgument(0).toString().contains("查询退款"));
            return response("ai");
        });
        service.send(7L,id,"ai","继续");
        assertEquals("AI_SERVING", state(desk));
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM ai_reception WHERE conversation_id=?",Integer.class,id));
    }

    @Test
    void h03OfflineTimeoutAndDrain() {
        ReceptionService closed = reception(false);
        assertThrows(BusinessException.class, () -> submit(closed));
        long t = submit(reception(true));
        assertEquals(t,submit(closed));
        jdbc.update("UPDATE ai_reception SET expires_at=NOW(3) WHERE id=?",t);
        assertEquals("TIMEOUT",closed.operate(20,t,action("CLAIM",t,"late")).get("state"));
        assertEquals("TIMEOUT",state(closed));
        assertEquals("TIMEOUT",state(closed));
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM ai_reception_event WHERE ticket_id=? AND kind='TIMEOUT'",Integer.class,t));
    }

    @Test
    void h04TwoOperatorsClaimOnlyOnce() throws Exception {
        ReceptionService desk = reception(true);
        long t = submit(desk);
        ExecutorService workers = Executors.newFixedThreadPool(2);
        CyclicBarrier gate = new CyclicBarrier(2);
        try {
            List<Future<Boolean>> results = new ArrayList<>();
            for (long op : new long[]{20,21}) results.add(workers.submit(() -> {
                gate.await(5,TimeUnit.SECONDS);
                try { desk.operate(op,t,action("CLAIM",t,"claim")); return true; }
                catch (BusinessException denied) { return false; }
            }));
            assertNotEquals(results.get(0).get(10,TimeUnit.SECONDS), results.get(1).get(10,TimeUnit.SECONDS));
            assertEquals("HUMAN_SERVING", state(desk));
            assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM ai_reception_event WHERE ticket_id=? AND kind='CLAIM'",Integer.class,t));
        } finally { workers.shutdownNow(); }
    }

    @Test
    void h05TakeoverStopsLateStreamEvenWhenNewRequestsDisabled() {
        long t = submit(reception(true));
        ReceptionService closed = reception(false);
        List<String> emitted = new ArrayList<>();
        doAnswer(call -> {
            closed.operate(20,t,action("CLAIM",t,"claim"));
            BiConsumer<String, Map<String,Object>> sink = call.getArgument(1);
            sink.accept("result", response("race"));
            return null;
        }).when(agent).stream(anyMap(), any());
        when(agent.cancel(anyString())).thenAnswer(call -> {
            assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
            return false;
        });
        assertThrows(BusinessException.class, () -> service.stream(7L,id,"race","查询订单",(e,d)->emitted.add(e)));
        verify(agent).cancel(anyString());
        assertFalse(emitted.contains("result"));
        assertTrue(messages.selectRecent(id,20).isEmpty());
        assertNotNull(sessions.cancelledVersion(id,"race"));
        assertEquals("HUMAN_SERVING",state(closed));
    }

    @Test
    void h06CancelledTicketCannotBeRevived() {
        ReceptionService desk = reception(true);
        long t = submit(desk);
        desk.user(7,id,action("CANCEL",t,"cancel"));
        assertThrows(BusinessException.class, () -> desk.operate(20,t,action("CLAIM",t,"late")));
        assertEquals(t,submit(desk));
        assertEquals("CANCELLED",state(desk));
        desk.user(7,id,action("SUBMIT",null,"new"));
        assertThrows(BusinessException.class, () -> submit(desk));
        assertThrows(BusinessException.class, () -> desk.operate(20,t,action("CLAIM",t,"late")));
    }

    @Test
    void h10RiskPrecedesQueueAndTakeoverAndReplay() {
        ReceptionService desk = reception(true);
        long t = submit(desk);
        assertEquals("BLOCKED",service.send(7L,id,"urgent","我胸，痛").getAssistantMessage().getSafetyStatus());
        assertEquals("QUEUING",state(desk));
        desk.operate(20,t,action("CLAIM",t,"claim"));
        List<String> events = new ArrayList<>();
        service.stream(7L,id,"urgent","我胸，痛",(e,d)->events.add(e));
        assertEquals(Arrays.asList("start","result","done"),events);
        assertEquals("BLOCKED",service.send(7L,id,"urgent2","继续").getAssistantMessage().getSafetyStatus());
        ReceptionCommand msg = action("MESSAGE",t,"risk");
        msg.text = "呼 吸 困 难";
        assertEquals(ReplyPolicy.URGENT_TEXT,assertThrows(BusinessException.class,()->desk.user(7,id,msg)).getMessage());
        assertEquals("HUMAN_SERVING",state(desk));
        verifyNoInteractions(agent);
    }

    @BeforeAll
    static void setupDatabase() throws Exception {
        String url = "jdbc:mysql://127.0.0.1:" + System.getenv("AI_TEST_MYSQL_PORT")
                + "/medicine_ai_round_test?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
        DriverManagerDataSource ds = new DriverManagerDataSource(url, "round_test", System.getenv("AI_TEST_MYSQL_PASSWORD"));
        jdbc = new JdbcTemplate(ds);
        Flyway.configure().dataSource(ds).load().migrate();
        MybatisConfiguration config = new MybatisConfiguration();
        config.setLogImpl(org.apache.ibatis.logging.nologging.NoLoggingImpl.class);
        config.setMapUnderscoreToCamelCase(true);
        config.addMapper(AiConversationMapper.class);
        config.addMapper(AiMessageMapper.class);
        MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(ds);
        factory.setConfiguration(config);
        factory.afterPropertiesSet();
        SqlSessionTemplate sql = new SqlSessionTemplate(factory.getObject());
        sessions = sql.getMapper(AiConversationMapper.class);
        messages = sql.getMapper(AiMessageMapper.class);
        ProxyFactory proxy = new ProxyFactory(new AiMessagePersistenceService(messages, sessions, JSON));
        proxy.addAdvice(new TransactionInterceptor(new DataSourceTransactionManager(ds),
                new AnnotationTransactionAttributeSource()));
        persistence = (AiMessagePersistenceService) proxy.getProxy();
    }

    @BeforeEach
    void setupConversation() {
        service = new AiConversationService(sessions, messages, agent, persistence,
                JSON, new ReplyPolicy(mock(CandidateVerifier.class), JSON));
        id = service.create(7L, null).getId();
    }

    private Map<String, Object> response(String key) {
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("requestId", key);
        raw.put("conversationId", id);
        raw.put("mode", "mock");
        raw.put("decision", "MOCK");
        Map<String, Object> draft = new LinkedHashMap<>();
        draft.put("riskLevel", "CAUTION");
        draft.put("intent", "OTC_CONSULTATION");
        draft.put("answer", "draft");
        draft.put("conversationTitle", "title");
        draft.put("missingQuestions", Collections.emptyList());
        draft.put("recommendations", Collections.emptyList());
        draft.put("needHumanHandoff", false);
        draft.put("promptVersion", "mock-1");
        draft.put("disclaimer", "test");
        raw.put("result", draft);
        return raw;
    }

    private AiConversationService withContext(boolean enabled) {
        return new AiConversationService(sessions, messages, agent, persistence, JSON,
                new ReplyPolicy(verifier, JSON, new ServiceEntries(true, "", "", "")), enabled);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> product(Map<String, Object> request, long spu) {
        long sku = spu == 11L ? 101L : 201L;
        Map<String, Object> raw = response((String) request.get("requestId"));
        raw.put("conversationId", request.get("conversationId"));
        raw.put("mode", "deepseek");
        raw.put("decision", "ALLOW");
        Map<String, Object> draft = (Map<String, Object>) raw.get("result");
        draft.put("riskLevel", "SELF_CARE");
        draft.put("intent", "DRUG_SEARCH");
        Map<String, Object> ref = new LinkedHashMap<>();
        ref.put("spuId", spu);
        ref.put("skuId", sku);
        Map<String, Object> item = new LinkedHashMap<>(ref);
        item.put("reason", "test");
        item.put("warnings", Collections.emptyList());
        draft.put("recommendations", Collections.singletonList(item));
        Map<String, Object> update = new LinkedHashMap<>();
        update.put("version", 1);
        update.put("topic", "CATALOG");
        update.put("pending", "NONE");
        update.put("products", Collections.singletonList(ref));
        raw.put("stateUpdate", update);
        return raw;
    }

    private final List<Map<String, Object>> inputs = new ArrayList<>();

    private void stubCatalog() {
        service = withContext(true);
        when(verifier.verify(anyList())).thenAnswer(call -> {
            Item item = call.<List<Item>>getArgument(0).get(0);
            Check check = new Check(item, Status.OK);
            check.name = item.spuId == 11L ? "商品甲" : "商品乙";
            check.specification = "规格一";
            return Collections.singletonList(check);
        });
        when(agent.run(anyMap())).thenAnswer(call -> {
            Map<String, Object> req = call.getArgument(0);
            inputs.add(req);
            return product(req, req.get("message").toString().contains("商品乙") ? 22L : 11L);
        });
        doAnswer(call -> {
            BiConsumer<String, Map<String, Object>> sink = call.getArgument(1);
            sink.accept("result", agent.run(call.getArgument(0)));
            return null;
        }).when(agent).stream(anyMap(), any());
    }

    private static void noState(Object value) {
        String body = JSON.valueToTree(value).toString();
        for (String key : Arrays.asList("conversationState", "stateUpdate", "contextJson", "sourceRound", "pending",
                "executionId", "activeRequestId", "deferredTasks", "sourceTaskId"))
            assertFalse(body.contains("\"" + key + "\":"), key);
    }

    @Test
    void a12CommittedContextSurvivesWindowAndRetryNeverReappliesIt() throws Exception {
        stubCatalog();
        for (int i = 0; i < 11; i++) service.send(7L, id, "prior-" + i, "查一下商品甲");
        SendMessageView first = service.send(7L, id, "r1", "查一下商品甲");
        noState(first);
        assertEquals(24, messages.selectRecent(id, 50).size());
        assertEquals(10, JSON.valueToTree(inputs.get(11)).path("recentMessages").size());
        List<String> events = new ArrayList<>();
        service.stream(7L, id, "r2", "它有什么规格", (event, value) -> {
            events.add(event);
            noState(value);
            if ("result".equals(event)) {
                assertEquals(2, messages.selectRound(id, "r2").size());
                assertEquals(26, sessions.selectOwned(7L, id).getVersion());
            }
        });
        assertEquals(Arrays.asList("start", "result", "done"), events);
        assertEquals(11, JSON.valueToTree(inputs.get(12)).at("/conversationState/products/0/spuId").intValue());
        assertEquals(23, JSON.valueToTree(inputs.get(12)).at("/conversationState/sourceRound").intValue());
        SendMessageView third = service.send(7L, id, "r3", "换个人问，查商品乙");
        noState(third);
        assertFalse(JSON.valueToTree(third).toString().contains("商品甲"));
        assertEquals("EMPTY", JSON.valueToTree(inputs.get(13)).at("/conversationState/topic").asText());
        String saved = sessions.selectOwned(7L, id).getContextJson();
        assertEquals(22, JSON.readTree(saved).at("/products/0/spuId").intValue());
        assertFalse(saved.contains("101") || saved.contains("商品甲"));
        assertEquals(first.getAssistantMessage().getId(),
                service.send(7L, id, "r1", "查一下商品甲").getAssistantMessage().getId());
        service.stream(7L, id, "r2", "它有什么规格", (event, value) -> noState(value));
        assertEquals(saved, sessions.selectOwned(7L, id).getContextJson());
        assertEquals(14, inputs.size());
        assertEquals("REQUEST_ID_CONFLICT", assertThrows(BusinessException.class,
                () -> service.send(7L, id, "r1", "查商品乙")).getErrorCode());
        noState(service.messages(7L, id, null, 100));
        noState(service.list(7L, 1, 10));
    }

    @Test
    void a13OwnerSessionCloseDeletionAndDisableFence() {
        stubCatalog();
        service.send(7L, id, "same", "查商品甲");
        assertThrows(BusinessException.class, () -> service.send(8L, id, "same", "查商品甲"));
        assertThrows(BusinessException.class, () -> service.messages(8L, id, null, 10));
        Long other = service.create(8L, null).getId();
        Long another = service.create(7L, null).getId();
        service.send(8L, other, "same", "查商品乙");
        service.stream(7L, another, "same", "查商品乙", (event, value) -> noState(value));
        for (Map<String, Object> req : inputs) {
            assertEquals("EMPTY", JSON.valueToTree(req).at("/conversationState/topic").asText());
            assertTrue(((List<?>) req.get("recentMessages")).isEmpty());
        }
        service.close(8L, other);
        assertNull(sessions.selectOwned(8L, other).getContextJson());
        assertThrows(BusinessException.class, () -> service.send(8L, other, "same", "查商品乙"));
        service.delete(7L, another);
        assertThrows(BusinessException.class, () -> service.stream(7L, another, "same", "查商品乙", (k,v) -> fail()));
        assertEquals(3, inputs.size());
        withContext(false).send(7L, id, "disabled", "查商品乙");
        assertFalse(inputs.get(3).containsKey("conversationState"));
        assertNull(sessions.selectOwned(7L, id).getContextJson());
        service.send(7L, id, "again", "查商品甲");
        assertEquals("EMPTY", JSON.valueToTree(inputs.get(4)).at("/conversationState/topic").asText());
    }

    @Test
    void failedSecondInsertPreservesPreviousStateAndRetryReplacesIt() {
        stubCatalog();
        service.send(7L, id, "first", "查商品甲");
        String before = sessions.selectOwned(7L, id).getContextJson();
        assertNotNull(before);
        doAnswer(call -> {
            jdbc.update("INSERT INTO ai_message(conversation_id,request_id,role,content) VALUES(?,?,'ASSISTANT','control')",
                    id, "collision");
            return product(call.getArgument(0), 22L);
        }).when(agent).run(anyMap());
        assertThrows(org.springframework.dao.DuplicateKeyException.class,
                () -> service.send(7L, id, "collision", "换人查商品乙"));
        assertEquals(before, sessions.selectOwned(7L, id).getContextJson());
        assertEquals(1, messages.selectRound(id, "collision").size());
        doAnswer(call -> product(call.getArgument(0), 22L)).when(agent).run(anyMap());
        service.send(7L, id, "new-key", "换人查商品乙");
        assertTrue(sessions.selectOwned(7L, id).getContextJson().contains("商品乙"));
    }

    @Test
    void a17CancelWhileStreamingRejectsLateResultAndEveryRetry() throws Exception {
        CountDownLatch running = new CountDownLatch(1);
        CountDownLatch finish = new CountDownLatch(1);
        List<String> events = new CopyOnWriteArrayList<>();
        doAnswer(call -> {
            Map<String, Object> request = call.getArgument(0);
            inputs.add(request);
            BiConsumer<String, Map<String, Object>> sink = call.getArgument(1);
            sink.accept("phase", Collections.singletonMap("code", "ANALYZING"));
            running.countDown();
            assertTrue(finish.await(10, TimeUnit.SECONDS));
            sink.accept("result", response("aborted"));
            return null;
        }).when(agent).stream(anyMap(), any());
        when(agent.cancel(anyString())).thenAnswer(call -> {
            assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
            assertEquals(1, sessions.cancelledVersion(id, "aborted"));
            return false; // 上游没有确认，模拟迟到的完整回复。
        });
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            Future<?> sending = pool.submit(() -> service.stream(7L, id, "aborted", "查库存", (name, value) -> {
                events.add(name);
                if ("start".equals(name)) assertEquals(1, ((Map<?, ?>) value).get("executionVersion"));
            }));
            assertTrue(running.await(8, TimeUnit.SECONDS));
            assertThrows(BusinessException.class, () -> service.cancel(8L, id, "aborted", 1));
            assertEquals("STALE", service.cancel(7L, id, "other", 1).get("status"));
            assertEquals("STALE", service.cancel(7L, id, "aborted", 3).get("status"));
            assertEquals("CANCELLED", service.cancel(7L, id, "aborted", 1).get("status"));
            assertEquals("CANCELLED", service.cancel(7L, id, "aborted", 1).get("status"));
            verify(agent, times(1)).cancel((String) inputs.get(0).get("executionId"));
            assertTrue(messages.selectRecent(id, 20).isEmpty());
            // 取消后立刻启动新一轮，旧执行的 finally 不能释放新租约。
            assertEquals(1, sessions.claim(id, 7L, 2, "new", "new-key"));
            finish.countDown();
            ExecutionException error = assertThrows(ExecutionException.class, () -> sending.get(8, TimeUnit.SECONDS));
            assertEquals("ROUND_CANCELLED", ((BusinessException) error.getCause()).getErrorCode());
            assertEquals(Arrays.asList("start", "phase"), events);
            assertEquals("new", sessions.selectOwned(7L, id).getActiveRequestId());
            assertTrue(messages.selectRound(id, "aborted").isEmpty());
            assertEquals("ROUND_CANCELLED", assertThrows(BusinessException.class,
                    () -> withContext(false).send(7L, id, "aborted", "查库存")).getErrorCode());
            assertThrows(BusinessException.class, () -> service.stream(7L, id, "aborted", "查库存", (k,v) -> fail()));
            verify(agent, never()).run(anyMap());
        } finally {
            finish.countDown();
            pool.shutdownNow();
        }
    }

    @Test
    void a10CancelAfterCommitReplaysOriginalReceipt() {
        when(agent.run(anyMap())).thenReturn(response("done"));
        SendMessageView receipt = service.send(7L, id, "done", "查商品");
        assertEquals("COMMITTED", service.cancel(7L, id, "done", 1).get("status"));
        assertNull(sessions.cancelledVersion(id, "done"));
        assertEquals(receipt.getAssistantMessage().getId(),
                service.send(7L, id, "done", "查商品").getAssistantMessage().getId());
        verify(agent).run(anyMap());
        verify(agent, never()).cancel(anyString());
    }

    @Test
    void a11AndA17CommitAndCancellationRaceHasExactlyOneWinner() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            for (int i = 0; i < 5; i++) {
                id = service.create(7L, null).getId();
                CyclicBarrier gate = new CyclicBarrier(2);
                doAnswer(call -> {
                    gate.await(6, TimeUnit.SECONDS);
                    return response("race");
                }).when(agent).run(anyMap());
                Future<String> writer = executor.submit(() -> {
                    try {
                        service.send(7L, id, "race", "查商品");
                        return "COMMITTED";
                    } catch (BusinessException e) {
                        assertEquals("ROUND_CANCELLED", e.getErrorCode());
                        return "CANCELLED";
                    }
                });
                Future<String> cancel = executor.submit(() -> {
                    gate.await(6, TimeUnit.SECONDS);
                    return service.cancel(7L, id, "race", 1).get("status");
                });
                String status = writer.get(8, TimeUnit.SECONDS);
                assertEquals(status, cancel.get(8, TimeUnit.SECONDS));
                assertEquals("CANCELLED".equals(status), sessions.cancelledVersion(id, "race") != null);
                assertEquals("CANCELLED".equals(status) ? 0 : 2, messages.selectRound(id, "race").size());
            }
        } finally {
            executor.shutdownNow();
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> taskReply(Map<String, Object> request) {
        inputs.add(request);
        Map<String, Object> raw = response((String) request.get("requestId"));
        boolean resume = "RESUME".equals(request.get("taskMode"));
        raw.put("mode", "deepseek");
        raw.put("decision", resume ? "ASK" : "INFO");
        Map<String, Object> hint = new LinkedHashMap<>();
        hint.put("version", 1);
        hint.put("code", resume ? "ASK_PRODUCT" : "PHARMACIST");
        raw.put("routing", hint);
        Map<String, Object> result = (Map<String, Object>) raw.get("result");
        result.put("intent", "OUT_OF_SCOPE");
        if (resume) result.put("missingQuestions", Collections.singletonList("ask"));
        else raw.put("deferredTasks", Arrays.asList("REFUND", "STOCK", "REFUND"));
        return raw;
    }

    @Test
    void deferredTasksAreScopedAndConsumedWithTheNewRound() {
        service = new AiConversationService(sessions, messages, agent, persistence, JSON,
                new ReplyPolicy(verifier, JSON, new ServiceEntries(true, "", "", "")), true, true);
        when(agent.run(anyMap())).thenAnswer(call -> taskReply(call.getArgument(0)));
        SendMessageView first = service.send(7L, id, "multi", "商品乙适合我吗，查库存，申请退款");
        assertEquals(2, first.getPendingTasks().size());
        String refund = first.getPendingTasks().get(0).getId();
        String stock = first.getPendingTasks().get(1).getId();
        String stored = sessions.selectOwned(7L, id).getPendingTasks();
        assertFalse(stored.contains("商品") || stored.contains("requestId"));
        assertEquals(2, service.messages(7L, id, null, 20).getPendingTasks().size());
        assertTrue(withContext(true).messages(7L, id, null, 20).getPendingTasks().isEmpty());
        assertThrows(BusinessException.class, () -> withContext(true).send(7L, id, "off", null, stock));
        assertThrows(BusinessException.class, () -> service.dismiss(8L, id, stock));
        Long other = service.create(7L, null).getId();
        assertThrows(BusinessException.class, () -> service.send(7L, other, "bad", null, stock));
        assertThrows(BusinessException.class, () -> service.send(7L, id, "bad", "越权内容", stock));
        assertEquals(1, service.dismiss(7L, id, refund).size());
        assertThrows(BusinessException.class, () -> service.dismiss(7L, id, refund));
        assertThrows(BusinessException.class, () -> service.send(7L, id, "stale", null, refund));
        SendMessageView continued = service.send(7L, id, "resume", null, stock);
        assertTrue(continued.getPendingTasks().isEmpty());
        assertEquals("ASK", continued.getAssistantMessage().getSafetyStatus());
        assertEquals("查商品库存", inputs.get(1).get("message"));
        assertEquals("EMPTY", JSON.valueToTree(inputs.get(1)).at("/conversationState/topic").asText());
        assertFalse(inputs.get(1).containsKey("taskId"));
        assertEquals(continued.getAssistantMessage().getId(),
                service.send(7L, id, "resume", null, stock).getAssistantMessage().getId());
        assertThrows(BusinessException.class, () -> service.send(7L, id, "resume", null, refund));
        assertThrows(BusinessException.class, () -> service.send(7L, id, "twice", null, stock));
        assertTrue(service.send(7L, id, "multi", "商品乙适合我吗，查库存，申请退款").getPendingTasks().isEmpty());
        assertEquals(2, inputs.size());
        assertNull(sessions.selectOwned(7L, id).getPendingTasks());
    }

    @Test
    void twoConcurrentRequestsAndLostReceipt() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch resume = new CountDownLatch(1);
        when(agent.run(anyMap())).thenAnswer(call -> {
            started.countDown();
            assertTrue(resume.await(10, TimeUnit.SECONDS));
            return response("first");
        });
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            Future<SendMessageView> first = pool.submit(() -> service.send(7L, id, "first", "message"));
            assertTrue(started.await(10, TimeUnit.SECONDS));
            for (String key : Arrays.asList("first", "second")) {
                BusinessException error = assertThrows(BusinessException.class,
                        () -> service.stream(7L, id, key, "message", (name, value) -> { }));
                assertEquals("CONVERSATION_BUSY", error.getErrorCode());
            }
            resume.countDown();
            Long savedId = first.get(10, TimeUnit.SECONDS).getAssistantMessage().getId();
            assertEquals(savedId, service.send(7L, id, "first", "message").getAssistantMessage().getId());
            assertEquals(2, messages.selectRound(id, "first").size());
            verify(agent, times(1)).run(anyMap());
        } finally {
            resume.countDown();
            pool.shutdownNow();
        }
    }

    @Test
    void closedDuringGenerationCannotCommit() {
        when(agent.run(anyMap())).thenAnswer(call -> {
            service.close(7L, id);
            return response("closing");
        });
        BusinessException error = assertThrows(BusinessException.class,
                () -> service.send(7L, id, "closing", "message"));
        assertEquals("ROUND_EXPIRED", error.getErrorCode());
        assertTrue(messages.selectRound(id, "closing").isEmpty());
    }

    @Test
    void expiryAndTakeoverFenceTheOldWriterAndRelease() {
        when(agent.run(anyMap())).thenAnswer(call -> {
            jdbc.update("UPDATE ai_conversation SET round_until=DATE_SUB(NOW(3),INTERVAL 1 SECOND) WHERE id=?", id);
            AiConversationEntity current = sessions.selectOwned(7L, id);
            assertEquals(0, sessions.updateAfterRound(id, 7L, current.getVersion(), "x", "CAUTION", "mock", null, null));
            assertEquals(1, sessions.claim(id, 7L, current.getVersion(), "other", "1234"));
            return response("expired");
        });
        assertEquals("ROUND_EXPIRED", assertThrows(BusinessException.class,
                () -> service.send(7L, id, "expired", "message")).getErrorCode());
        assertEquals(0, sessions.claim(id, 7L, sessions.selectOwned(7L, id).getVersion(), "other", "1234"));
        assertTrue(messages.selectRound(id, "expired").isEmpty());
    }

    @Test
    void secondInsertFailureRollsBackFirstInsertAndConversationUpdate() {
        when(agent.run(anyMap())).thenAnswer(call -> {
            // 与助手消息制造唯一键冲突，事务外写入一条控制记录。
            jdbc.update("INSERT INTO ai_message(conversation_id,request_id,role,content) VALUES(?,?,'ASSISTANT','control')",
                    id, "conflict");
            return response("conflict");
        });
        assertThrows(org.springframework.dao.DuplicateKeyException.class,
                () -> service.send(7L, id, "conflict", "message"));
        assertEquals(1, messages.selectRound(id, "conflict").size());
        assertEquals("control", messages.selectRound(id, "conflict").get(0).getContent());
        assertNull(sessions.selectOwned(7L, id).getRiskLevel());
        assertEquals(1, sessions.claim(id, 7L, sessions.selectOwned(7L, id).getVersion(), "other", "1234"));
    }
}

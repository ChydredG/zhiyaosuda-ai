package com.medicine.cloud.aichat.service;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** 严格枚举标签。追踪号、会话、商品、原文和异常消息不参与聚合。 */
@Component
public final class AiMetrics {
    private static final String VERSION = "4.2";
    private final MeterRegistry registry;

    public AiMetrics(MeterRegistry registry) { this.registry = registry; }

    private static String label(Object value, String... allowed) {
        return Arrays.asList(allowed).contains(value) ? (String)value : "OTHER";
    }

    void body(long started, boolean stream) {
        Timer.builder("medicine.ai.first.body").tags("version", VERSION, "transport",stream ? "SSE" : "SYNC")
                .publishPercentileHistogram().register(registry).record(System.nanoTime()-started,TimeUnit.NANOSECONDS);
    }

    void round(String status, Object entry, ReplyPolicy.Refusal refusal) {
        if (refusal != null)
            registry.counter("medicine.ai.refusal","version",VERSION,"reason",refusal.name()).increment();
        String route = label(entry, "ASK_ROLE","ASK_PRODUCT","ASK_CHOICE","ASK_SUBJECT","ASK_SPEC",
                "ASK_ORDER","ASK_REFUND","ASK_NEED","SUPPORT","PHARMACIST","CLINICIAN","CART",
                "ORDERS","LEAFLET","COVERAGE","ACCOUNT","HELP","SCOPE","UNAVAILABLE");
        if ("VERIFIED".equals(status)) route = "CATALOG";
        registry.counter("medicine.ai.round","version",VERSION,"route",route,
                "decision",label(status,"ASK","INFO","VERIFIED","BLOCKED","MOCK","UNAVAILABLE","NO_MATCH")).increment();
    }

    void failure(String code) {
        registry.counter("medicine.ai.failure","version",VERSION,"reason",label(code,
                "AGENT_UNAVAILABLE","AGENT_RESPONSE_INVALID","ROUND_CANCELLED","ROUND_EXPIRED","AI_PAUSED",
                "CONVERSATION_BUSY","REQUEST_ID_CONFLICT","INTERNAL","ORDER_UNAVAILABLE","OFFLINE",
                "CHANNEL_DENIED","CATALOG_UNAVAILABLE","URGENT","REFERENCE_UNAVAILABLE")).increment();
    }

    void reference(String outcome) {
        registry.counter("medicine.ai.reference","version",VERSION,"result",label(outcome,
                "AMBIGUOUS","NO_EVIDENCE","UNAVAILABLE","RECHECK_REJECTED","PUBLISHED")).increment();
    }

    void retry(String kind) {
        registry.counter("medicine.ai.retry","version",VERSION,"kind",
                label(kind,"ROUND_REPLAY","SUBMIT_REPLAY","EVENT_REPLAY")).increment();
    }

    void reception(String stage, String role) {
        registry.counter("medicine.ai.reception","version",VERSION,
                "stage",label(stage,"DISPLAYED","CONFIRMED","ACCEPTED","CLAIMED","TIMEOUT","CANCEL","END"),
                "role",label(role,"SUPPORT","PHARMACIST","CLINICIAN")).increment();
    }

    void committed(String kind, String role) {
        String stage = "SUBMIT".equals(kind) ? "ACCEPTED" : "CLAIM".equals(kind) ? "CLAIMED" : kind;
        if (!Arrays.asList("ACCEPTED","CLAIMED","TIMEOUT","CANCEL","END").contains(stage)) return;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() { reception(stage, role); }
        });
    }
}

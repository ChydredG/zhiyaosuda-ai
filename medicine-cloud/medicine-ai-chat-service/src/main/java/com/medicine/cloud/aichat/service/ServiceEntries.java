package com.medicine.cloud.aichat.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** 只在输出消息时绑定当前渠道。数据库、Python 和浏览器输入不能指定跳转地址。 */
@Component
public class ServiceEntries {
    private final boolean enabled;
    private final boolean orderRead;
    private final Map<String, String> urls = new HashMap<>();

    public ServiceEntries(boolean enabled, String support, String pharmacist, String clinician) {
        this(enabled, support, pharmacist, clinician, false);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public ServiceEntries(@Value("${medicine.routing.enabled:false}") boolean enabled,
                          @Value("${medicine.routing.support-url:}") String support,
                          @Value("${medicine.routing.pharmacist-url:}") String pharmacist,
                          @Value("${medicine.routing.clinician-url:}") String clinician,
                          @Value("${medicine.reception.order-read:false}") boolean orderRead) {
        this.orderRead = orderRead;
        this.enabled = enabled;
        configure("SUPPORT", support);
        configure("PHARMACIST", pharmacist);
        configure("CLINICIAN", clinician);
    }

    private void configure(String target, String url) {
        if (url == null || url.trim().isEmpty()) return;
        try {
            URI uri = URI.create(url.trim());
            if ("https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null
                    && uri.getRawUserInfo() == null && uri.getRawFragment() == null
                    && uri.getPort() <= 65535 && uri.getPort() != 0) {
                urls.put(target, uri.toASCIIString());
            }
        } catch (IllegalArgumentException ignored) {
            // 配置无效视为入口未开通，避免在日志中暴露地址。
        }
    }

    boolean enabled() { return enabled; }

    Map<String, String> directory() {
        return enabled ? new LinkedHashMap<>(urls) : java.util.Collections.emptyMap();
    }

    Map<String, Object> present(Map<String, Object> saved, String status) {
        if (saved == null) return null;
        Map<String, Object> view = new LinkedHashMap<>(saved);
        Object code = view.remove("entryCodeV1");
        view.remove("referenceV1");
        view.remove("citation");
        view.remove("serviceAction");
        if (!enabled || !(code instanceof String) || !Boolean.FALSE.equals(view.get("needHumanHandoff"))
                || !"CAUTION".equals(view.get("riskLevel"))) return view;

        Map<String, Object> action = new LinkedHashMap<>();
        action.put("version", 1);
        if (orderRead && ("ASK_ORDER".equals(code) || "ASK_REFUND".equals(code)) && "ASK".equals(status)) {
            action.put("kind", "NAVIGATE");
            action.put("target", "ORDERS");
        } else if ("ASK_ROLE".equals(code) && "ASK".equals(status)) {
            action.put("kind", "CHOOSE");
        } else if ("INFO".equals(status)) {
            switch ((String) code) {
                case "SUPPORT": case "PHARMACIST": case "CLINICIAN":
                    action.put("kind", "CONTACT");
                    action.put("target", code);
                    action.put("available", urls.containsKey(code));
                    if (urls.containsKey(code)) action.put("url", urls.get(code));
                    break;
                case "CART": case "ORDERS":
                    action.put("kind", "NAVIGATE");
                    action.put("target", code);
                    break;
                default: return view;
            }
        } else return view;
        view.put("serviceAction", action);
        return view;
    }
}

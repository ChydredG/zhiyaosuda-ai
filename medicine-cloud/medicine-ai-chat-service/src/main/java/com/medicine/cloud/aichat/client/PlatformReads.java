package com.medicine.cloud.aichat.client;

import com.medicine.cloud.common.exception.BusinessException;
import com.medicine.cloud.common.security.SecurityHeaders;
import com.medicine.cloud.contract.order.OrderDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;

@Component
public class PlatformReads {
    private final RestTemplate http;
    private final HttpHeaders headers = new HttpHeaders();
    private final String orders;
    private final String accounts;

    public PlatformReads(RestTemplateBuilder builder, @Value("${medicine.internal-token}") String token,
                         @Value("${medicine.order-base-url}") String orders,
                         @Value("${medicine.account-base-url}") String accounts) {
        this.orders = orders + "/internal/orders/ai/digests";
        this.accounts = accounts + "/internal/accounts/ai/active-admin";
        this.http = builder.setConnectTimeout(Duration.ofSeconds(1)).setReadTimeout(Duration.ofSeconds(2)).build();
        headers.set(SecurityHeaders.INTERNAL_TOKEN, token);
    }

    public boolean activeAdmin(long id) {
        try {
            return Boolean.TRUE.equals(http.postForObject(accounts, new HttpEntity<>(id, headers), Boolean.class));
        } catch (RestClientException unavailable) {
            return false;
        }
    }

    public List<OrderDigest> orders(long userId, Long orderId) {
        OrderDigest.Query query = new OrderDigest.Query();
        query.userId = userId;
        query.orderId = orderId;
        try {
            OrderDigest[] rows = http.postForObject(orders, new HttpEntity<>(query, headers), OrderDigest[].class);
            if (rows != null && rows.length <= 20 && (orderId == null || rows.length == 1)) {
                for (OrderDigest row : rows) {
                    if (row == null || row.id == null || row.id <= 0 || orderId != null && !orderId.equals(row.id)
                            || row.suffix == null || !row.suffix.matches("[a-zA-Z0-9]{1,4}")
                            || row.updated == null || !row.updated.matches("[0-9]{4}-[0-9]{2}-[0-9]{2} [0-9]{2}:[0-9]{2}:[0-9]{2}"))
                        throw unavailable();
                    if (!Arrays.asList("PENDING_PROCESSING","PREPARING","DELIVERING","COMPLETED","CANCELLED",
                            "REFUNDED","INVENTORY_RESERVING","INVENTORY_EXCEPTION").contains(row.status)) row.status = null;
                    if (orderId == null || !Arrays.asList("WAITING_ACCEPT","WAITING_PICKUP","DELIVERING","COMPLETED",
                            "EXCEPTION").contains(row.delivery)) row.delivery = null;
                    if (orderId == null) row.refunded = false;
                }
                return Arrays.asList(rows);
            }
        } catch (RestClientException ignored) {
            // 归属失效、下游超时与非法数据均不回显服务响应或订单是否存在。
        }
        throw unavailable();
    }

    private BusinessException unavailable() {
        return new BusinessException("ORDER_UNAVAILABLE", "暂时无法核实所选订单，请在我的订单中查看");
    }
}

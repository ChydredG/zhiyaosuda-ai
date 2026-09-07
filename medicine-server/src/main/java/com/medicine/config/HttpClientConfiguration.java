package com.medicine.config;

import org.apache.http.client.config.RequestConfig;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.impl.conn.PoolingHttpClientConnectionManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class HttpClientConfiguration {

    @Bean
    public PoolingHttpClientConnectionManager connectionManager() {
        PoolingHttpClientConnectionManager manager =
                new PoolingHttpClientConnectionManager();

        // 整个连接池最多保留多少连接
        manager.setMaxTotal(50);

        // 同一个地址最多使用多少连接
        manager.setDefaultMaxPerRoute(10);

        return manager;
    }

    @Bean
    public RequestConfig agentRequestConfig() {
        return RequestConfig.custom()
                // 建立TCP连接的最长等待时间
                .setConnectTimeout(3000)

                // 从连接池申请连接的最长等待时间
                .setConnectionRequestTimeout(3000)

                // 等待Python返回数据的最长时间
                .setSocketTimeout(50000)
                .build();
    }

    @Bean(destroyMethod = "close")
    public CloseableHttpClient agentHttpClient(
            PoolingHttpClientConnectionManager connectionManager,
            RequestConfig agentRequestConfig) {

        return HttpClients.custom()
                .setConnectionManager(connectionManager)
                .setDefaultRequestConfig(agentRequestConfig)
                .evictExpiredConnections()
                .build();
    }
}

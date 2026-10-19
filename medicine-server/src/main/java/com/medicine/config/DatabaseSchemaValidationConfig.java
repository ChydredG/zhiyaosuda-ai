package com.medicine.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** 在开发环境启动时尽早发现数据库迁移缺失，避免请求阶段才返回 500。 */
@Configuration
@Profile("dev")
@ConditionalOnProperty(prefix = "medicine.database", name = "schema-validation-enabled", havingValue = "true", matchIfMissing = true)
public class DatabaseSchemaValidationConfig {

    private static final List<String> REQUIRED_OBJECTS = Arrays.asList(
            "TABLE:rider",
            "TABLE:delivery_event",
            "TABLE:inventory_change",
            "COLUMN:orders.pay_status",
            "COLUMN:orders.rider_id",
            "COLUMN:orders.delivery_status",
            "COLUMN:inventory_change.operator_type"
    );

    @Bean
    public ApplicationRunner databaseSchemaValidator(JdbcTemplate jdbcTemplate) {
        return args -> {
            List<String> missing = REQUIRED_OBJECTS.stream()
                    .filter(object -> !exists(jdbcTemplate, object))
                    .collect(Collectors.toList());
            if (!missing.isEmpty()) {
                throw new IllegalStateException("数据库结构未升级到 V009，缺少：" + String.join(", ", missing)
                        + "。请先执行 scripts/upgrade-database.ps1。");
            }
        };
    }

    private boolean exists(JdbcTemplate jdbcTemplate, String object) {
        if (object.startsWith("TABLE:")) {
            String table = object.substring("TABLE:".length());
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = ?",
                    Integer.class,
                    table
            );
            return count != null && count > 0;
        }

        String[] parts = object.substring("COLUMN:".length()).split("\\.", 2);
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?",
                Integer.class,
                parts[0],
                parts[1]
        );
        return count != null && count > 0;
    }
}

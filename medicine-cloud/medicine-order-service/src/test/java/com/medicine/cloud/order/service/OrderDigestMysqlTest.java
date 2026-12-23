package com.medicine.cloud.order.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.spring.MybatisSqlSessionFactoryBean;
import com.medicine.cloud.common.exception.BusinessException;
import com.medicine.cloud.contract.order.OrderDigest;
import com.medicine.cloud.order.mapper.OrderMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 与 AI 事务测试共享隔离端口，临时表仅本连接可见。 */
@EnabledIfEnvironmentVariable(named = "AI_TEST_MYSQL_PORT", matches = "[0-9]+")
class OrderDigestMysqlTest {
    @Test
    void a16ProjectionAndRevocation() throws Exception {
        String url = "jdbc:mysql://127.0.0.1:" + System.getenv("AI_TEST_MYSQL_PORT")
                + "/medicine_ai_round_test?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
        SingleConnectionDataSource ds = new SingleConnectionDataSource(url,"round_test",System.getenv("AI_TEST_MYSQL_PASSWORD"),true);
        try {
            JdbcTemplate db = new JdbcTemplate(ds);
            db.execute("CREATE TEMPORARY TABLE orders(id BIGINT PRIMARY KEY,user_id BIGINT,order_no VARCHAR(50),"
                    + "status VARCHAR(30),delivery_status VARCHAR(30),pay_status VARCHAR(20),refund_time DATETIME,"
                    + "update_time DATETIME, receiver_name VARCHAR(40))");
            db.update("INSERT INTO orders VALUES(42,8,'mock-42','COMPLETED','COMPLETED','PAID',NULL,NOW(),'private'),"
                    + "(43,7,'ORD3344','CANCELLED',NULL,'REFUNDED',NOW(),NOW(),'hidden'),"
                    + "(44,7,'ORD4455','DELIVERING','DELIVERING','PAID',NULL,NOW(),'hidden')");
            MybatisConfiguration cfg = new MybatisConfiguration();
            cfg.setMapUnderscoreToCamelCase(true);
            cfg.addMapper(OrderMapper.class);
            MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();
            factory.setDataSource(ds);
            factory.setConfiguration(cfg);
            factory.afterPropertiesSet();
            OrderMapper mapper = new SqlSessionTemplate(factory.getObject()).getMapper(OrderMapper.class);
            OrderApplicationService service = new OrderApplicationService(mapper,null,null,null,null,null,null,null);
            OrderDigest.Query q = new OrderDigest.Query();
            assertThrows(BusinessException.class,()-> service.digests(q));
            q.userId = 7L;
            List<OrderDigest> choices = service.digests(q);
            assertEquals(2,choices.size());
            assertEquals("4455",choices.get(0).suffix);
            assertNull(choices.get(0).delivery);
            assertFalse(choices.get(1).refunded);
            q.orderId = 42L;
            assertThrows(BusinessException.class,()-> service.digests(q));
            q.orderId = 43L;
            assertTrue(service.digests(q).get(0).refunded);
            assertNull(service.digests(q).get(0).delivery);
            q.orderId = 44L;
            assertEquals("DELIVERING",service.digests(q).get(0).delivery);
            assertFalse(service.digests(q).get(0).refunded);
            assertNotNull(service.digests(q).get(0).updated);
            db.update("UPDATE orders SET user_id=8 WHERE id=44");
            assertThrows(BusinessException.class,()-> service.digests(q));
        } finally { ds.destroy(); }
    }
}

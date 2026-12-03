package com.erp.integration.ecommerce.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Component
@ConfigurationProperties(prefix = "integration.ecommerce")
public class EcommerceIntegrationProperties {

    private boolean enabled = false;
    private String baseUrl;
    /** 电商售后接口地址，留空时回退 baseUrl */
    private String aftersaleBaseUrl;
    private String token;
    private String sourceSystem = "ECOMMERCE";
    /** 兜底客户：仅当平台完全不提供买家标识时使用，不推荐配置；有买家 ID 时会自动建档 */
    private Long defaultCustomerId;
    private Long salerId;
    private BigDecimal defaultTaxRate = BigDecimal.ZERO;
    private boolean autoAudit = false;
    private int pageSize = 100;
    private long syncIntervalMs = 60000L;
    private int retryLimit = 10;
    private LocalDateTime initialCursor = LocalDateTime.of(2000, 1, 1, 0, 0);
    private Reconcile reconcile = new Reconcile();
    private Event event = new Event();

    @Data
    public static class Event {
        /** 是否开启 MQ 事件消费；关闭时只走 API 拉取 */
        private boolean enabled = false;
    }

    @Data
    public static class Reconcile {
        private boolean enabled = false;
        private int days = 3;
        private String cron = "0 30 2 * * ?";
    }
}

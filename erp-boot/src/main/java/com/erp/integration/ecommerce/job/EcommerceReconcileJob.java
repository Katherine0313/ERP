package com.erp.integration.ecommerce.job;

import com.erp.integration.ecommerce.config.EcommerceIntegrationProperties;
import com.erp.integration.ecommerce.service.EcommerceReconcileService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class EcommerceReconcileJob {

    private static final Logger log = LoggerFactory.getLogger(EcommerceReconcileJob.class);

    private final EcommerceIntegrationProperties properties;
    private final EcommerceReconcileService reconcileService;

    public EcommerceReconcileJob(EcommerceIntegrationProperties properties,
                                 EcommerceReconcileService reconcileService) {
        this.properties = properties;
        this.reconcileService = reconcileService;
    }

    @Scheduled(cron = "${integration.ecommerce.reconcile.cron:0 30 2 * * ?}")
    public void run() {
        if (!properties.getReconcile().isEnabled()) {
            return;
        }
        int days = Math.max(1, properties.getReconcile().getDays());
        for (int i = 1; i <= days; i++) {
            LocalDate date = LocalDate.now().minusDays(i);
            try {
                var result = reconcileService.reconcile(date);
                log.info("电商订单对账完成 date={} status={} expected={} actual={} mismatch={}",
                        date, result.getStatus(), result.getExpectedCount(),
                        result.getActualCount(), result.getMismatchCount());
            } catch (Exception e) {
                log.error("电商订单对账失败 date={}", date, e);
            }
        }
    }
}

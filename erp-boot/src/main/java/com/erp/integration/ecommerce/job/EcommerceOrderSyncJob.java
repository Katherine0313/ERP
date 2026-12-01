package com.erp.integration.ecommerce.job;

import com.erp.integration.ecommerce.service.EcommerceIntegrationService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class EcommerceOrderSyncJob {

    private final EcommerceIntegrationService integrationService;

    public EcommerceOrderSyncJob(EcommerceIntegrationService integrationService) {
        this.integrationService = integrationService;
    }

    @Scheduled(fixedDelayString = "${integration.ecommerce.sync-interval-ms:60000}",
            initialDelayString = "${integration.ecommerce.sync-interval-ms:60000}")
    public void sync() {
        integrationService.scheduledSync();
    }
}

package com.erp.integration.ecommerce.service;

import com.erp.integration.ecommerce.client.EcommerceIntegrationException;
import com.erp.integration.ecommerce.config.EcommerceIntegrationProperties;
import com.erp.integration.ecommerce.dto.EcommerceOrder;
import com.erp.integration.ecommerce.dto.EcommerceSyncResult;
import com.erp.integration.ecommerce.entity.SalesExternalOrder;
import com.erp.integration.ecommerce.mapper.SalesExternalOrderMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class ExternalOrderFailureService {

    private final EcommerceIntegrationProperties properties;
    private final SalesExternalOrderMapper externalOrderMapper;

    public ExternalOrderFailureService(EcommerceIntegrationProperties properties,
                                       SalesExternalOrderMapper externalOrderMapper) {
        this.properties = properties;
        this.externalOrderMapper = externalOrderMapper;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public EcommerceSyncResult recordFailure(EcommerceOrder order, String rawPayload, String payloadHash,
                                             String bizHash, String requestedStatus, String errorMessage) {
        String orderNo = order.getOrderNo().trim();
        SalesExternalOrder current = externalOrderMapper.selectBySourceOrderNoForUpdate(
                properties.getSourceSystem(), orderNo);
        if (current != null && EcommerceSyncStatus.SUCCESS.equals(current.getSyncStatus())
                && !EcommerceSyncStatus.MANUAL.equals(requestedStatus)) {
            return EcommerceSyncResult.of(orderNo, EcommerceSyncStatus.SUCCESS,
                    current.getErpOrderId(), "已成功同步，忽略失败回写");
        }

        String status = requestedStatus;
        int retryCount = 0;
        LocalDateTime nextRetryTime = null;
        String storedError = errorMessage;
        if (EcommerceSyncStatus.RETRY.equals(requestedStatus)) {
            retryCount = current == null || current.getRetryCount() == null ? 1 : current.getRetryCount() + 1;
            if (retryCount > properties.getRetryLimit()) {
                status = EcommerceSyncStatus.MANUAL;
                storedError = "技术失败超过重试上限：" + errorMessage;
            } else {
                nextRetryTime = LocalDateTime.now().plusMinutes(retryDelayMinutes(retryCount));
            }
        }

        LocalDateTime now = LocalDateTime.now();
        SalesExternalOrder failure = new SalesExternalOrder();
        failure.setSourceSystem(properties.getSourceSystem());
        failure.setSourceOrderId(order.getId() == null ? null : String.valueOf(order.getId()));
        failure.setSourceOrderNo(orderNo);
        failure.setSourceStatus(order.getOrderStatus());
        failure.setSourceUpdatedAt(order.getUpdatedAt());
        failure.setPayloadHash(payloadHash);
        failure.setBizHash(bizHash);
        failure.setSyncStatus(status);
        failure.setLastAction(EcommerceSyncStatus.MANUAL.equals(status) ? EcommerceSyncAction.MANUAL : null);
        failure.setLastActionTime(EcommerceSyncStatus.MANUAL.equals(status) ? now : null);
        failure.setRetryCount(retryCount);
        failure.setNextRetryTime(nextRetryTime);
        failure.setLastError(ExternalOrderSyncService.truncateError(storedError));
        failure.setRawPayload(rawPayload);
        failure.setCreateTime(now);
        failure.setUpdateTime(now);
        externalOrderMapper.upsertFailure(failure);
        return EcommerceSyncResult.of(orderNo, status, null, storedError);
    }

    static long retryDelayMinutes(int retryCount) {
        return switch (retryCount) {
            case 1 -> 1;
            case 2 -> 5;
            case 3 -> 15;
            default -> 60;
        };
    }

    static String technicalError(Throwable error) {
        if (error instanceof EcommerceIntegrationException) {
            return error.getMessage();
        }
        return "同步技术异常：" + error.getClass().getSimpleName();
    }
}

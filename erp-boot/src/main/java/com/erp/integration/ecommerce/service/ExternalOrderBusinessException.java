package com.erp.integration.ecommerce.service;

import lombok.Getter;

@Getter
public class ExternalOrderBusinessException extends RuntimeException {

    private final String syncStatus;

    public ExternalOrderBusinessException(String syncStatus, String message) {
        super(message);
        this.syncStatus = syncStatus;
    }

    public static ExternalOrderBusinessException waitingMapping(String message) {
        return new ExternalOrderBusinessException(EcommerceSyncStatus.WAITING_MAPPING, message);
    }

    public static ExternalOrderBusinessException manual(String message) {
        return new ExternalOrderBusinessException(EcommerceSyncStatus.MANUAL, message);
    }
}

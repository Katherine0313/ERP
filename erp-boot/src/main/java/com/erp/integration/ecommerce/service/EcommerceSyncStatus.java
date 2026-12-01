package com.erp.integration.ecommerce.service;

public final class EcommerceSyncStatus {

    public static final String PENDING = "PENDING";
    public static final String SUCCESS = "SUCCESS";
    public static final String IGNORED = "IGNORED";
    public static final String WAITING_MAPPING = "WAITING_MAPPING";
    public static final String RETRY = "RETRY";
    public static final String MANUAL = "MANUAL";

    private EcommerceSyncStatus() {
    }
}

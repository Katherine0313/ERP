package com.erp.integration.ecommerce.client;

public class EcommerceIntegrationException extends RuntimeException {

    public EcommerceIntegrationException(String message) {
        super(message);
    }

    public EcommerceIntegrationException(String message, Throwable cause) {
        super(message, cause);
    }
}

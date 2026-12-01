package com.erp.integration.ecommerce.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EcommerceSyncResult {

    private String sourceOrderNo;
    private String syncStatus;
    private Long erpOrderId;
    private String message;

    public static EcommerceSyncResult of(String orderNo, String status, Long erpOrderId, String message) {
        return new EcommerceSyncResult(orderNo, status, erpOrderId, message);
    }
}

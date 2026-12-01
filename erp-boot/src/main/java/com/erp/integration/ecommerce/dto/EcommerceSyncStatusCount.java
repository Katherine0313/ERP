package com.erp.integration.ecommerce.dto;

import lombok.Data;

@Data
public class EcommerceSyncStatusCount {

    private String syncStatus;
    private Long total;
}

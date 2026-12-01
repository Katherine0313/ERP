package com.erp.integration.ecommerce.dto;

import lombok.Data;

@Data
public class EcommerceMappingSaveDTO {

    private String entityType;
    private String sourceKey;
    private Long erpId;
    private Boolean enabled = Boolean.TRUE;
}

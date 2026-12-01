package com.erp.integration.ecommerce.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SalesExternalEntityMap {

    private Long id;
    private String sourceSystem;
    private String entityType;
    private String sourceKey;
    private Long erpId;
    private Boolean enabled;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

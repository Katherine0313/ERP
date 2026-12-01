package com.erp.integration.ecommerce.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class EcommerceMappingVO {

    private Long id;
    private String sourceSystem;
    private String entityType;
    private String sourceKey;
    private Long erpId;
    private String erpName;
    private Boolean enabled;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

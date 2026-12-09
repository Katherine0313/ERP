package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 供应商列表行及下拉选项。 */
@Data
public class SupplierVO {

    private Long id;
    private String supplierNo;
    private String name;
    private String supplierType;
    private String supplierCategory;
    private String contacts;
    private String mobile;
    private String phone;
    private String email;
    private BigDecimal taxRate;
    private BigDecimal beginNeedPay;
    private Integer sort;
    private Boolean enabled;
    private LocalDateTime createTime;
}

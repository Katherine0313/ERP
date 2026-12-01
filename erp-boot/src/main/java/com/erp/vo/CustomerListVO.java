package com.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 客户列表行及下拉选项。 */
@Data
public class CustomerListVO {

    private Long id;
    private String customerNo;
    private String customerType;
    private String name;
    private String companyName;
    private String contacts;
    private String mobile;
    private String phone;
    private String email;
    private BigDecimal taxRate;
    private String customerLevel;
    private BigDecimal beginNeedGet;
    private Integer sort;
    private Boolean enabled;
    private LocalDateTime createTime;
}

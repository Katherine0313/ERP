package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 客户档案，对应 basic_customer 表。
 *
 * <p>个人客户的公司全称、法定代表人与税号由后端强制清空；
 * tenantId 为多租户预留，当前单租户恒为 0。
 */
@Data
public class Customer {

    private Long id;
    private Long tenantId;
    private String customerNo;
    /** 客户类型：1企业客户 2个人客户 */
    private String customerType;
    /** 客户分类：RETAIL零售散客 WHOLESALE经销商 CORP企业大客户 INTERNAL内部门店 */
    private String customerCategory;
    private String name;
    private String companyName;
    private String legalPerson;
    private String contacts;
    private String mobile;
    private String phone;
    private String fax;
    private String email;
    private String taxNum;
    private BigDecimal taxRate;
    private String customerLevel;
    private String bankName;
    private String accountNumber;
    private String address;
    private String postCode;
    private BigDecimal beginNeedGet;
    private Integer sort;
    private Boolean enabled;
    private String remark;
    private String deleteFlag;
    private String deletedToken;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

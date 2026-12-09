package com.erp.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 供应商档案，对应 basic_supplier 表。 */
@Data
public class Supplier {

    private Long id;
    private Long tenantId;
    /** 供应商编号，后端生成 SP+6位 */
    private String supplierNo;
    private String name;
    /** 1企业 2个人 */
    private String supplierType;
    /** GOODS商品 MATERIAL原材料 SERVICE服务 OTHER其他 */
    private String supplierCategory;
    private String contacts;
    private String mobile;
    private String phone;
    private String fax;
    private String email;
    private String taxNum;
    private BigDecimal taxRate;
    private String bankName;
    private String accountNumber;
    private String address;
    private String postCode;
    /** 期初应付；有采购单据后只读 */
    private BigDecimal beginNeedPay;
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

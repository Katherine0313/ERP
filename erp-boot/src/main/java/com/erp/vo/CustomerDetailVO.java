package com.erp.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/** 客户详情。 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CustomerDetailVO extends CustomerListVO {

    private String legalPerson;
    private String fax;
    private String taxNum;
    private String bankName;
    private String accountNumber;
    private String address;
    private String postCode;
    private String remark;
    private LocalDateTime updateTime;
}

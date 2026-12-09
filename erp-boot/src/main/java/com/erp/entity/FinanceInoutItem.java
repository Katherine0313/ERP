package com.erp.entity;

import lombok.Data;

import java.time.LocalDateTime;

/** 其他收支类别。 */
@Data
public class FinanceInoutItem {

    private Long id;
    private String itemName;
    private String direction;
    private String status;
    private String remark;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private String deleteFlag;
    private String deletedToken;
}

package com.erp.vo;

import lombok.Data;

/** 收支类别列表/详情行。 */
@Data
public class FinanceInoutItemListVO {

    private Long id;
    private String itemName;
    private String direction;
    private String status;
    private String remark;
}

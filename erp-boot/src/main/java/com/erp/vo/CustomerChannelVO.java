package com.erp.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 客户渠道账号。 */
@Data
public class CustomerChannelVO {

    private Long id;
    private Long customerId;
    /** 仅重复绑定校验时返回，列表接口不填充 */
    private String customerName;
    /** 渠道：ECOMMERCE电商 / POS门店 / MANUAL手工 */
    private String channel;
    private String channelAccount;
    private String channelAccountName;
    private String remark;
    private Boolean enabled;
    private LocalDateTime createTime;
}

package com.erp.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 客户渠道账号映射，对应 basic_customer_channel 表。
 *
 * <p>一个客户在一个渠道下只能有一个账号：唯一键为 (tenant_id, channel, channel_account)。
 * 该表只保存绑定关系，解绑即物理删除。
 */
@Data
public class CustomerChannel {

    private Long id;
    private Long tenantId;
    private Long customerId;
    /** 渠道：ECOMMERCE电商 / POS门店 / MANUAL手工 */
    private String channel;
    /** 渠道侧账号：电商用户ID / 门店卡号 / 手机号 */
    private String channelAccount;
    /** 渠道侧名称快照，仅用于人工核对 */
    private String channelAccountName;
    private String remark;
    private Boolean enabled;
    private Long createdBy;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

package com.erp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 客户渠道账号新增参数。 */
@Data
public class CustomerChannelSaveDTO {

    @NotBlank(message = "渠道不能为空")
    @Size(max = 20, message = "渠道长度不能超过20个字符")
    private String channel;

    @NotBlank(message = "渠道账号不能为空")
    @Size(max = 128, message = "渠道账号长度不能超过128个字符")
    private String channelAccount;

    @Size(max = 100, message = "渠道账号名称长度不能超过100个字符")
    private String channelAccountName;

    @Size(max = 255, message = "备注长度不能超过255个字符")
    private String remark;
}

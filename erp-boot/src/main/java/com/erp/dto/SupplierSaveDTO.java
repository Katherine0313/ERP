package com.erp.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/** 供应商新增/修改入参；供应商编号由后端维护。 */
@Data
public class SupplierSaveDTO {

    @NotBlank(message = "供应商名称不能为空")
    @Size(max = 100, message = "供应商名称不能超过100个字符")
    private String name;

    @Pattern(regexp = "[12]", message = "供应商类型只能是1或2")
    private String supplierType;

    @Size(max = 20, message = "供应商分类不能超过20个字符")
    private String supplierCategory;

    @Size(max = 50, message = "联系人不能超过50个字符")
    private String contacts;

    @Size(max = 30, message = "手机号码不能超过30个字符")
    private String mobile;

    @Size(max = 30, message = "联系电话不能超过30个字符")
    private String phone;

    @Size(max = 30, message = "传真不能超过30个字符")
    private String fax;

    @Size(max = 100, message = "电子邮箱不能超过100个字符")
    private String email;

    @Size(max = 18, message = "纳税人识别号不能超过18个字符")
    private String taxNum;

    @DecimalMin(value = "0", message = "税率不能小于0")
    @DecimalMax(value = "100", message = "税率不能大于100")
    @Digits(integer = 3, fraction = 4, message = "税率最多保留4位小数")
    private BigDecimal taxRate;

    @Size(max = 100, message = "开户行不能超过100个字符")
    private String bankName;

    @Size(max = 50, message = "银行账号不能超过50个字符")
    private String accountNumber;

    @Size(max = 255, message = "地址不能超过255个字符")
    private String address;

    @Size(max = 10, message = "邮政编码不能超过10个字符")
    private String postCode;

    /** 期初应付，仅新建时生效 */
    @Digits(integer = 18, fraction = 6, message = "期初应付最多保留6位小数")
    private BigDecimal beginNeedPay;

    /** 排序：留空自动排到末尾，填写则租户内不能重复 */
    @Min(value = 0, message = "排序值不能小于0")
    private Integer sort;

    private Boolean enabled;

    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;
}

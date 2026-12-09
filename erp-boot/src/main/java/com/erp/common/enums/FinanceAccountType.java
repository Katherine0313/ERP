package com.erp.common.enums;

/**
 * 财务账户类型。
 *
 * <p>数据库存枚举名（CASH/BANK/WECHAT/ALIPAY/PLATFORM/OTHER），
 * 后端校验、下拉文案统一从这里取，避免各处散落字符串常量。
 */
public enum FinanceAccountType {

    CASH("现金"),
    BANK("银行"),
    WECHAT("微信"),
    ALIPAY("支付宝"),
    PLATFORM("平台清算"),
    OTHER("其他");

    private final String label;

    FinanceAccountType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static boolean isValid(String code) {
        if (code == null) {
            return false;
        }
        for (FinanceAccountType type : values()) {
            if (type.name().equals(code)) {
                return true;
            }
        }
        return false;
    }

    public static String labelOf(String code) {
        for (FinanceAccountType type : values()) {
            if (type.name().equals(code)) {
                return type.label;
            }
        }
        return code;
    }
}

package com.erp.helper;

import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

/**
 * 单据审核策略，读取系统配置 bill.force.audit。
 *
 * <p>true：新建单据保持草稿，需人工审核后生效（默认，保持历史行为）。
 * false：新建单据保存后立即自动审核，即「保存即生效」。
 */
@Component
public class BillAuditPolicy {

    /** 系统配置键 */
    public static final String CFG_FORCE_AUDIT = "bill.force.audit";

    @Resource
    private SysConfigCache sysConfigCache;

    public boolean isForceAudit() {
        return sysConfigCache.getBool(CFG_FORCE_AUDIT, true);
    }
}

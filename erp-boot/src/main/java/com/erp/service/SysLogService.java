package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.SysLogQueryDTO;
import com.erp.entity.SysOperationLog;
import com.erp.vo.SysLoginLogVO;
import com.erp.vo.SysOperationLogVO;

/** 日志管理：操作日志 + 登录日志。 */
public interface SysLogService {

    PageResult<SysOperationLogVO> operationPage(SysLogQueryDTO query);

    PageResult<SysLoginLogVO> loginPage(SysLogQueryDTO query);

    /** 异步写操作日志，失败不影响业务 */
    void saveOperationAsync(SysOperationLog record);

    /** 写登录日志；成功失败都记 */
    void recordLogin(String username, Long userId, String loginType,
                     String ip, String userAgent, boolean success, String msg);
}

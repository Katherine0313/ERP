package com.erp.service.impl;

import com.erp.common.result.PageResult;
import com.erp.dto.SysLogQueryDTO;
import com.erp.entity.SysLoginLog;
import com.erp.entity.SysOperationLog;
import com.erp.mapper.SysLoginLogMapper;
import com.erp.mapper.SysOperationLogMapper;
import com.erp.service.SysLogService;
import com.erp.vo.SysLoginLogVO;
import com.erp.vo.SysOperationLogVO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/** 日志实现：写操作全部包 try-catch，日志故障不能反噬业务。 */
@Slf4j
@Service
public class SysLogServiceImpl implements SysLogService {

    @Resource
    private SysOperationLogMapper sysOperationLogMapper;

    @Resource
    private SysLoginLogMapper sysLoginLogMapper;

    @Override
    public PageResult<SysOperationLogVO> operationPage(SysLogQueryDTO query) {
        SysLogQueryDTO q = normalize(query);
        long total = sysOperationLogMapper.countPage(q);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        int offset = (q.getPageNum() - 1) * q.getPageSize();
        return PageResult.of(total, sysOperationLogMapper.selectPage(q, offset, q.getPageSize()));
    }

    @Override
    public PageResult<SysLoginLogVO> loginPage(SysLogQueryDTO query) {
        SysLogQueryDTO q = normalize(query);
        long total = sysLoginLogMapper.countPage(q);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        int offset = (q.getPageNum() - 1) * q.getPageSize();
        return PageResult.of(total, sysLoginLogMapper.selectPage(q, offset, q.getPageSize()));
    }

    @Override
    @Async("logExecutor")
    public void saveOperationAsync(SysOperationLog record) {
        try {
            if (record.getCreateTime() == null) {
                record.setCreateTime(LocalDateTime.now());
            }
            sysOperationLogMapper.insert(record);
        } catch (Exception e) {
            // 日志写失败只打印，不能影响业务
            log.warn("操作日志写入失败", e);
        }
    }

    @Override
    public void recordLogin(String username, Long userId, String loginType,
                            String ip, String userAgent, boolean success, String msg) {
        try {
            SysLoginLog record = new SysLoginLog();
            record.setUsername(username);
            record.setUserId(userId);
            record.setLoginType(loginType == null ? "WEB" : loginType.toUpperCase());
            record.setStatus(success ? 0 : 1);
            record.setMsg(msg);
            record.setIp(ip);
            record.setUserAgent(userAgent);
            record.setLoginTime(LocalDateTime.now());
            sysLoginLogMapper.insert(record);
        } catch (Exception e) {
            log.warn("登录日志写入失败", e);
        }
    }

    private SysLogQueryDTO normalize(SysLogQueryDTO query) {
        SysLogQueryDTO q = query == null ? new SysLogQueryDTO() : query;
        int pageNum = q.getPageNum() == null || q.getPageNum() < 1 ? 1 : q.getPageNum();
        int pageSize = q.getPageSize() == null || q.getPageSize() < 1 ? 20 : Math.min(q.getPageSize(), 100);
        q.setPageNum(pageNum);
        q.setPageSize(pageSize);
        if (q.getKeyword() != null) {
            q.setKeyword(q.getKeyword().trim());
        }
        return q;
    }
}

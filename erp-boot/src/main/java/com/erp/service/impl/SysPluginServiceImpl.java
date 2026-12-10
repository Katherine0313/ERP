package com.erp.service.impl;

import com.erp.common.context.AdminContext;
import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.SysPluginQueryDTO;
import com.erp.mapper.SysPluginMapper;
import com.erp.service.SysPluginService;
import com.erp.vo.SysPluginVO;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** 插件管理实现。 */
@Service
public class SysPluginServiceImpl implements SysPluginService {

    /** 允许的状态：安装后未启动 / 运行中 / 已停止 */
    private static final Set<String> STATUSES = Set.of("INSTALLED", "STARTED", "STOPPED");

    @Resource
    private SysPluginMapper sysPluginMapper;

    @Override
    public PageResult<SysPluginVO> page(SysPluginQueryDTO query) {
        SysPluginQueryDTO q = query == null ? new SysPluginQueryDTO() : query;
        int pageNum = q.getPageNum() == null || q.getPageNum() < 1 ? 1 : q.getPageNum();
        int pageSize = q.getPageSize() == null || q.getPageSize() < 1 ? 20 : Math.min(q.getPageSize(), 100);
        q.setPageNum(pageNum);
        q.setPageSize(pageSize);
        if (q.getKeyword() != null) {
            q.setKeyword(q.getKeyword().trim());
        }
        long total = sysPluginMapper.countPage(q);
        if (total == 0) {
            return PageResult.of(0L, List.of());
        }
        return PageResult.of(total, sysPluginMapper.selectPage(q, (pageNum - 1) * pageSize, pageSize));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, String status) {
        if (status == null || !STATUSES.contains(status.trim().toUpperCase())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "插件状态只能是 INSTALLED / STARTED / STOPPED");
        }
        if (sysPluginMapper.selectById(id) == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "插件不存在");
        }
        sysPluginMapper.updateStatus(id, status.trim().toUpperCase(),
                AdminContext.getAdminId(), LocalDateTime.now());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        if (sysPluginMapper.selectById(id) == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "插件不存在");
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        sysPluginMapper.softDelete(id, token, AdminContext.getAdminId(), LocalDateTime.now());
    }
}

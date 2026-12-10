package com.erp.service.impl;

import com.erp.common.context.AdminContext;
import com.erp.common.exception.BusinessException;
import com.erp.dto.SysConfigSaveDTO;
import com.erp.helper.SysConfigCache;
import com.erp.mapper.SysConfigMapper;
import com.erp.service.SysConfigService;
import com.erp.vo.SysConfigVO;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** 配置实现：保存后立刻刷新内存缓存，业务侧无需重启。 */
@Service
public class SysConfigServiceImpl implements SysConfigService {

    @Resource
    private SysConfigMapper sysConfigMapper;

    @Resource
    private SysConfigCache sysConfigCache;

    @Override
    public List<SysConfigVO> list(String group) {
        if (group == null || group.isBlank()) {
            return sysConfigMapper.selectAll();
        }
        return sysConfigMapper.selectByGroup(group.trim().toUpperCase());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void save(List<SysConfigSaveDTO> items) {
        if (items == null || items.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "配置项不能为空");
        }
        Long userId = AdminContext.getAdminId();
        LocalDateTime now = LocalDateTime.now();
        for (SysConfigSaveDTO item : items) {
            if (item.getId() == null) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "配置项 id 不能为空");
            }
            if (sysConfigMapper.selectById(item.getId()) == null) {
                throw new BusinessException(HttpStatus.NOT_FOUND, "配置项不存在：" + item.getId());
            }
            sysConfigMapper.updateValue(item.getId(), item.getConfigValue(), userId, now);
        }
        sysConfigCache.refresh();
    }
}

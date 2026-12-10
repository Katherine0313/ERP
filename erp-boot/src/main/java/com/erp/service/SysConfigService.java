package com.erp.service;

import com.erp.dto.SysConfigSaveDTO;
import com.erp.vo.SysConfigVO;

import java.util.List;

/** 系统配置与平台配置。 */
public interface SysConfigService {

    /** 按分组查询；group 为空时返回全部 */
    List<SysConfigVO> list(String group);

    /** 批量保存配置值，保存后刷新缓存 */
    void save(List<SysConfigSaveDTO> items);
}

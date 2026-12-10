package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.SysPluginQueryDTO;
import com.erp.vo.SysPluginVO;

/** 插件管理：一期只登记与状态切换，不做热加载。 */
public interface SysPluginService {

    PageResult<SysPluginVO> page(SysPluginQueryDTO query);

    /** 切换状态：STARTED / STOPPED */
    void updateStatus(Long id, String status);

    void delete(Long id);
}

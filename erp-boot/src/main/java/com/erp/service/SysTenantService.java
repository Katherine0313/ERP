package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.SysTenantQueryDTO;
import com.erp.dto.SysTenantSaveDTO;
import com.erp.vo.SysTenantVO;

/** 租户管理：一期只做档案与状态，不做数据隔离。 */
public interface SysTenantService {

    PageResult<SysTenantVO> page(SysTenantQueryDTO query);

    void create(SysTenantSaveDTO dto);

    void update(Long id, SysTenantSaveDTO dto);

    void delete(Long id);
}

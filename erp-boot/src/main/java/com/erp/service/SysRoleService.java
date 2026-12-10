package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.SysRoleQueryDTO;
import com.erp.dto.SysRoleSaveDTO;
import com.erp.vo.SysRoleMenuVO;
import com.erp.vo.SysRoleVO;

import java.util.List;

/** 角色管理。 */
public interface SysRoleService {

    PageResult<SysRoleVO> page(SysRoleQueryDTO query);

    /** 启用状态的角色下拉 */
    List<SysRoleVO> listOptions();

    void create(SysRoleSaveDTO dto);

    void update(Long id, SysRoleSaveDTO dto);

    void delete(Long id);

    /** 授权面板：全量菜单树 + 已勾选 id */
    SysRoleMenuVO menuTree(Long roleId);

    /** 保存角色菜单（全删全插） */
    void saveMenus(Long roleId, List<Long> menuIds);
}

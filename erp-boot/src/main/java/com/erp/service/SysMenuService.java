package com.erp.service;

import com.erp.dto.SysMenuQueryDTO;
import com.erp.dto.SysMenuSaveDTO;
import com.erp.vo.SysMenuVO;

import java.util.List;

/** 菜单与权限点管理。 */
public interface SysMenuService {

    /** 全量菜单树（含按钮），管理页用 */
    List<SysMenuVO> tree(SysMenuQueryDTO query);

    void create(SysMenuSaveDTO dto);

    void update(Long id, SysMenuSaveDTO dto);

    /** 删除（有子节点或已被角色引用时拒绝） */
    void delete(Long id);

    /** 当前用户可见菜单树（只含目录与菜单），侧边栏数据源 */
    List<SysMenuVO> currentUserMenus();
}

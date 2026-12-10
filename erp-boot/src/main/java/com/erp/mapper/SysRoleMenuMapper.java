package com.erp.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 角色菜单关联 Mapper，纯映射表，物理删除。 */
@Mapper
public interface SysRoleMenuMapper {

    /** 按角色删全部关联（授权时先删后插） */
    int deleteByRoleId(@Param("roleId") Long roleId);

    /** 批量插入 */
    int batchInsert(@Param("roleId") Long roleId, @Param("menuIds") List<Long> menuIds,
                    @Param("createTime") LocalDateTime createTime);

    /** 角色已授权的菜单 id 集合 */
    List<Long> selectMenuIdsByRoleId(@Param("roleId") Long roleId);

    /** 菜单下绑定的角色数，删除菜单前校验 */
    long countByMenuId(@Param("menuId") Long menuId);
}

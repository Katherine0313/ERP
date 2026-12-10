package com.erp.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 用户角色关联 Mapper，纯映射表，物理删除。 */
@Mapper
public interface SysUserRoleMapper {

    /** 按用户删全部关联（改角色时先删后插） */
    int deleteByUserId(@Param("userId") Long userId);

    /** 批量插入 */
    int batchInsert(@Param("userId") Long userId, @Param("roleIds") List<Long> roleIds,
                    @Param("createTime") LocalDateTime createTime);

    /** 用户的角色 id 集合 */
    List<Long> selectRoleIdsByUserId(@Param("userId") Long userId);

    /** 角色下绑定的用户数，删除角色前校验 */
    long countByRoleId(@Param("roleId") Long roleId);
}

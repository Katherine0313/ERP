package com.erp.mapper;

import com.erp.dto.SysRoleQueryDTO;
import com.erp.entity.SysRole;
import com.erp.vo.SysRoleVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 角色 Mapper，SQL 写在 resources/mapper/SysRoleMapper.xml。 */
@Mapper
public interface SysRoleMapper {

    List<SysRoleVO> selectPage(@Param("query") SysRoleQueryDTO query,
                               @Param("offset") int offset, @Param("size") int size);

    long countPage(@Param("query") SysRoleQueryDTO query);

    /** 启用状态的角色下拉 */
    List<SysRoleVO> selectOptions();

    SysRole selectById(@Param("id") Long id);

    int insert(SysRole role);

    int update(SysRole role);

    int softDelete(@Param("id") Long id, @Param("deletedToken") String deletedToken,
                   @Param("updatedBy") Long updatedBy, @Param("updateTime") LocalDateTime updateTime);

    long countByCode(@Param("roleCode") String roleCode, @Param("excludeId") Long excludeId);

    /** 用户的角色编码集合（登录装载 JWT 用） */
    List<String> selectRoleCodesByUserId(@Param("userId") Long userId);

    /** 用户的角色实体集合（含 dataScope / priceScope） */
    List<SysRole> selectRolesByUserId(@Param("userId") Long userId);
}

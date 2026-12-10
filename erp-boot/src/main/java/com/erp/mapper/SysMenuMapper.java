package com.erp.mapper;

import com.erp.dto.SysMenuQueryDTO;
import com.erp.entity.SysMenu;
import com.erp.vo.SysMenuVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 菜单 Mapper，SQL 写在 resources/mapper/SysMenuMapper.xml。 */
@Mapper
public interface SysMenuMapper {

    /** 查询全部菜单（扁平），由 Service 组树 */
    List<SysMenuVO> selectList(@Param("query") SysMenuQueryDTO query);

    SysMenu selectById(@Param("id") Long id);

    int insert(SysMenu menu);

    int update(SysMenu menu);

    int softDelete(@Param("id") Long id, @Param("deletedToken") String deletedToken,
                   @Param("updatedBy") Long updatedBy, @Param("updateTime") LocalDateTime updateTime);

    long countChildren(@Param("parentId") Long parentId);

    long countByPerms(@Param("perms") String perms, @Param("excludeId") Long excludeId);

    /** 用户拥有的权限串集合（登录装载 JWT 用） */
    List<String> selectPermsByUserId(@Param("userId") Long userId);

    /** 用户可见菜单（只含 M 目录与 C 菜单），由 Service 组树 */
    List<SysMenuVO> selectMenusByUserId(@Param("userId") Long userId);
}

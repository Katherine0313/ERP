package com.erp.mapper;

import com.erp.dto.SysUserQueryDTO;
import com.erp.entity.Admin;
import com.erp.vo.SysUserVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 管理员 / 用户 Mapper，SQL 写在 resources/mapper/AdminMapper.xml。
 *
 * <p>admin 表同时是登录账号表与用户管理表，因此这里既有登录用的 findXxx，
 * 也有用户管理用的 selectUserPage / insertUser 等。
 */
@Mapper
public interface AdminMapper {

    /** 按登录账号查管理员（只取未删除的），查不到返回 null */
    Admin findByUsername(@Param("username") String username);

    /** 按手机号查管理员（只取未删除的），查不到返回 null */
    Admin findByPhone(@Param("phone") String phone);

    /** 按主键查管理员（只取未删除的） */
    Admin selectById(@Param("id") Long id);

    /** 注册：新增管理员，自增主键回填到 id */
    int insert(Admin admin);

    /** 用户分页查询 */
    List<SysUserVO> selectUserPage(@Param("query") SysUserQueryDTO query,
                                   @Param("offset") int offset,
                                   @Param("size") int size);

    /** 用户分页总数 */
    long countUserPage(@Param("query") SysUserQueryDTO query);

    /** 用户管理：新增用户，自增主键回填到 id */
    int insertUser(Admin admin);

    /** 用户管理：修改用户基础信息 */
    int updateUser(Admin admin);

    /** 启用/停用 */
    int updateUserStatus(@Param("id") Long id, @Param("status") Integer status,
                         @Param("updateTime") LocalDateTime updateTime);

    /** 重置密码 */
    int updateUserPassword(@Param("id") Long id, @Param("password") String password,
                           @Param("updateTime") LocalDateTime updateTime);

    /** 登录成功后回写最后登录时间与 IP */
    int updateLastLogin(@Param("id") Long id, @Param("loginTime") LocalDateTime loginTime,
                        @Param("loginIp") String loginIp);

    /** 软删除用户 */
    int softDeleteUser(@Param("id") Long id, @Param("deletedToken") String deletedToken,
                       @Param("updateTime") LocalDateTime updateTime);

    /** 账号唯一性校验，excludeId 用于修改时排除自身 */
    long countByUsername(@Param("username") String username, @Param("excludeId") Long excludeId);

    /** 手机号唯一性校验 */
    long countByPhone(@Param("phone") String phone, @Param("excludeId") Long excludeId);

    /** 部门下未删除的用户数，删除部门前校验 */
    long countByDept(@Param("deptId") Long deptId);
}

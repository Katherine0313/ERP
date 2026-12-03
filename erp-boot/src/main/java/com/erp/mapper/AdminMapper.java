package com.erp.mapper;

import com.erp.entity.Admin;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 管理员 Mapper，SQL 写在 resources/mapper/AdminMapper.xml。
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
}

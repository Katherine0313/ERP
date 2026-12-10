package com.erp.service;

import com.erp.common.result.PageResult;
import com.erp.dto.SysUserQueryDTO;
import com.erp.dto.SysUserSaveDTO;
import com.erp.vo.CurrentUserVO;
import com.erp.vo.SysUserVO;

/** 用户管理（admin 表）。 */
public interface SysUserService {

    PageResult<SysUserVO> page(SysUserQueryDTO query);

    /** 用户详情，含已分配角色 */
    SysUserVO detail(Long id);

    /** 新增用户，事务内写 admin + sys_user_role */
    Long create(SysUserSaveDTO dto);

    /** 修改用户；dto.password 为空表示不改密码 */
    void update(Long id, SysUserSaveDTO dto);

    /** 启用停用 */
    void updateStatus(Long id, Integer status);

    /** 重置密码 */
    void resetPassword(Long id, String password);

    /** 删除（软删），不允许删自己 */
    void delete(Long id);

    /** 当前登录用户：用户 + 角色 + 权限 + 可见菜单 */
    CurrentUserVO currentUser();
}

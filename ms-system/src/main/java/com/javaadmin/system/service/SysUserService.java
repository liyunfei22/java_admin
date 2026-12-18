package com.javaadmin.system.service;

import com.javaadmin.core.page.PageResult;
import com.javaadmin.system.dto.SysUserDTO;
import com.javaadmin.system.vo.SysUserVO;

/**
 * 用户服务：单表 CRUD 之上叠加业务规则（查重/密码编码/脱敏），Controller 只做参数绑定与响应。
 */
public interface SysUserService {

    PageResult<SysUserVO> page(long pageNum, long pageSize, String username, Integer status);

    SysUserVO getById(Long id);

    Long create(SysUserDTO dto);

    void update(SysUserDTO dto);

    void delete(Long id);
}
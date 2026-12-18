package com.javaadmin.system.service;

import com.javaadmin.core.page.PageResult;
import com.javaadmin.system.dto.SysRoleDTO;
import com.javaadmin.system.vo.SysRoleVO;

public interface SysRoleService {

    PageResult<SysRoleVO> page(long pageNum, long pageSize, String roleName, Integer status);

    SysRoleVO getById(Long id);

    Long create(SysRoleDTO dto);

    void update(SysRoleDTO dto);

    void delete(Long id);
}
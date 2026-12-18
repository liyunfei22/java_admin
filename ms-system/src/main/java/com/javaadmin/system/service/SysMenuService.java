package com.javaadmin.system.service;

import com.javaadmin.system.dto.SysMenuDTO;
import com.javaadmin.system.vo.SysMenuVO;

import java.util.List;

public interface SysMenuService {

    /** 全量菜单树（管理端配置用） */
    List<SysMenuVO> tree();

    SysMenuVO getById(Long id);

    Long create(SysMenuDTO dto);

    void update(SysMenuDTO dto);

    void delete(Long id);
}
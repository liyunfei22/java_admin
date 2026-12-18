package com.javaadmin.system.converter;

import com.javaadmin.system.dto.SysRoleDTO;
import com.javaadmin.system.entity.SysRole;
import com.javaadmin.system.vo.SysRoleVO;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface SysRoleConverter {

    SysRole toEntity(SysRoleDTO dto);

    SysRoleVO toVO(SysRole entity);

    List<SysRoleVO> toVOList(List<SysRole> entities);
}
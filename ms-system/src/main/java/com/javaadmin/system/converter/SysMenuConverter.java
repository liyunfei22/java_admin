package com.javaadmin.system.converter;

import com.javaadmin.system.dto.SysMenuDTO;
import com.javaadmin.system.entity.SysMenu;
import com.javaadmin.system.vo.SysMenuVO;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface SysMenuConverter {

    SysMenu toEntity(SysMenuDTO dto);

    SysMenuVO toVO(SysMenu entity);

    List<SysMenuVO> toVOList(List<SysMenu> entities);
}
package com.javaadmin.system.converter;

import com.javaadmin.system.dto.SysUserDTO;
import com.javaadmin.system.entity.SysUser;
import com.javaadmin.system.vo.SysUserVO;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

import java.util.List;

/**
 * DTO ↔ Entity ↔ VO 转换器（MapStruct：编译期生成实现，字段类型不匹配直接编译报错——比反射 BeanUtils 安全一个量级）。
 * <p>映射约定：
 * - DTO → Entity：密码原样透传（密码的 BCrypt 编码在 Service 做，转换层不掺业务）
 * - Entity → VO：自动跳过 password（VO 无此字段）
 */
@Mapper(componentModel = "spring")
public interface SysUserConverter {

    SysUser toEntity(SysUserDTO dto);

    SysUserVO toVO(SysUser entity);

    List<SysUserVO> toVOList(List<SysUser> entities);

    /** 把 DTO 的非空变化合并到既有实体（更新场景：走一遍到 VO 的思维，字段级可控） */
    void updateEntity(SysUserDTO dto, @MappingTarget SysUser entity);
}
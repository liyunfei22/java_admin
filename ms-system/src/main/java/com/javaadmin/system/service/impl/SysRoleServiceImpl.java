package com.javaadmin.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.javaadmin.core.exception.BusinessException;
import com.javaadmin.core.page.PageResult;
import com.javaadmin.core.result.ResultCode;
import com.javaadmin.system.converter.SysRoleConverter;
import com.javaadmin.system.dto.SysRoleDTO;
import com.javaadmin.system.entity.SysRole;
import com.javaadmin.system.mapper.SysRoleMapper;
import com.javaadmin.system.service.SysRoleService;
import com.javaadmin.system.vo.SysRoleVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 角色服务：结构与用户服务同构（查重/分页/逻辑删除）。
 * 教学提示：唯一业务差异是 roleKey 查重——「同一套 CRUD 骨架，替换校验规则」正是
 * 分层架构让业务代码平均化、可预测的原因。
 */
@Service
@RequiredArgsConstructor
public class SysRoleServiceImpl implements SysRoleService {

    private final SysRoleMapper roleMapper;
    private final SysRoleConverter roleConverter;

    @Override
    public PageResult<SysRoleVO> page(long pageNum, long pageSize, String roleName, Integer status) {
        LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<SysRole>()
                .like(StringUtils.hasText(roleName), SysRole::getRoleName, roleName)
                .eq(status != null, SysRole::getStatus, status)
                .orderByAsc(SysRole::getSort);
        Page<SysRole> page = roleMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        return PageResult.of(roleConverter.toVOList(page.getRecords()), page.getTotal(), pageNum, pageSize);
    }

    @Override
    public SysRoleVO getById(Long id) {
        return roleConverter.toVO(requireRole(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(SysRoleDTO dto) {
        checkRoleKeyUnique(dto.getRoleKey(), null);
        SysRole role = roleConverter.toEntity(dto);
        roleMapper.insert(role);
        return role.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(SysRoleDTO dto) {
        requireRole(dto.getId());
        checkRoleKeyUnique(dto.getRoleKey(), dto.getId());
        roleMapper.updateById(roleConverter.toEntity(dto));
    }

    @Override
    public void delete(Long id) {
        requireRole(id);
        roleMapper.deleteById(id);
    }

    private SysRole requireRole(Long id) {
        if (id == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "角色 id 不能为空");
        }
        SysRole role = roleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "角色不存在");
        }
        return role;
    }

    private void checkRoleKeyUnique(String roleKey, Long excludeId) {
        if (!StringUtils.hasText(roleKey)) {
            return;
        }
        Long count = roleMapper.selectCount(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleKey, roleKey)
                .ne(excludeId != null, SysRole::getId, excludeId));
        if (count != null && count > 0) {
            throw new BusinessException(ResultCode.ROLE_KEY_EXISTS);
        }
    }
}
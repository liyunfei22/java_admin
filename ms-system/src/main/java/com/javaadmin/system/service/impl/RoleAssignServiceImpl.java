package com.javaadmin.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.javaadmin.core.exception.BusinessException;
import com.javaadmin.core.result.ResultCode;
import com.javaadmin.system.dto.RoleAssignDTO;
import com.javaadmin.system.entity.SysUserRole;
import com.javaadmin.system.mapper.SysUserMapper;
import com.javaadmin.system.mapper.SysUserRoleMapper;
import com.javaadmin.system.service.RoleAssignService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.List;

/**
 * 角色分配实现。学什么：「先删后插」是关联表更新的标准姿势——
 * updateById 语义不适合 N:M 挂接（无法增量 diff），全量覆盖更简单且幂等；
 * 分配动作必须 @Transactional：删与插要么都成、要么都回滚。
 */
@Service
@RequiredArgsConstructor
public class RoleAssignServiceImpl implements RoleAssignService {

    private final SysUserRoleMapper userRoleMapper;
    private final SysUserMapper userMapper;
    private final PermissionServiceImpl permissionService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignRoles(RoleAssignDTO dto) {
        if (dto.getUserId() == null || userMapper.selectById(dto.getUserId()) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        // 1. 删旧
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getUserId, dto.getUserId()));
        // 2. 插新（配了才插，空角色=清空授权）
        if (!CollectionUtils.isEmpty(dto.getRoleIds())) {
            for (Long roleId : dto.getRoleIds()) {
                SysUserRole userRole = new SysUserRole();
                userRole.setUserId(dto.getUserId());
                userRole.setRoleId(roleId);
                userRoleMapper.insert(userRole);
            }
        }
        // 3. 权限缓存立即失效（这是「改权限最迟 1 请求生效」的落点）
        permissionService.invalidate(dto.getUserId());
    }

    @Override
    public List<Long> getUserRoleIds(Long userId) {
        return userRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                        .eq(SysUserRole::getUserId, userId))
                .stream().map(SysUserRole::getRoleId).toList();
    }
}
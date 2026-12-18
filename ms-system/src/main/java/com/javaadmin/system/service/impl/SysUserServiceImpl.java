package com.javaadmin.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.javaadmin.core.exception.BusinessException;
import com.javaadmin.core.page.PageResult;
import com.javaadmin.core.result.ResultCode;
import com.javaadmin.system.converter.SysUserConverter;
import com.javaadmin.system.dto.SysUserDTO;
import com.javaadmin.system.entity.SysUser;
import com.javaadmin.system.mapper.SysUserMapper;
import com.javaadmin.system.service.SysUserService;
import com.javaadmin.system.vo.SysUserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 用户服务实现。
 * 学什么（本节三个知识点）：
 * 1) 条件构造器 LambdaQueryWrapper：类型安全的动态查询条件——「调用方组条件、框架拼 SQL」，
 *    杜绝字符串拼接 SQL 注入；
 * 2) BCrypt 单向哈希：登录走 matches(candidate, hash) 比对，库中永无明文；每次随机盐，
 *    同密码两次 hash 不同，防止彩虹表；
 * 3) 逻辑删除：removeById 实际执行 UPDATE deleted=1（配好拦截器后透明生效，List 查询自动过滤）。
 */
@Service
@RequiredArgsConstructor
public class SysUserServiceImpl implements SysUserService {

    private final SysUserMapper userMapper;
    private final SysUserConverter userConverter;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    public PageResult<SysUserVO> page(long pageNum, long pageSize, String username, Integer status) {
        // 动态条件：条件为 null/空则不参与拼接
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .like(StringUtils.hasText(username), SysUser::getUsername, username)
                .eq(status != null, SysUser::getStatus, status)
                .orderByDesc(SysUser::getCreateTime);

        // 分页插件拦截：自动拼接 LIMIT 与总数查询（COUNT 查询同样走条件构造器）
        Page<SysUser> page = userMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        return PageResult.of(userConverter.toVOList(page.getRecords()), page.getTotal(), pageNum, pageSize);
    }

    @Override
    public SysUserVO getById(Long id) {
        SysUser user = userMapper.selectById(id);
        return userConverter.toVO(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(SysUserDTO dto) {
        checkUsernameUnique(dto.getUsername(), null);

        SysUser user = userConverter.toEntity(dto);
        if (!StringUtils.hasText(user.getPassword())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "创建用户必须设置密码");
        }
        user.setPassword(passwordEncoder.encode(user.getPassword())); // BCrypt 编码后入库
        userMapper.insert(user);
        return user.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(SysUserDTO dto) {
        SysUser user = requireUser(dto.getId());
        checkUsernameUnique(dto.getUsername(), dto.getId());

        // null 字段不覆盖（NullValuePropertyMappingStrategy.IGNORE）：
        // 未传的 password/status 等保持原值；前端省略字段不会误清空
        userConverter.updateEntity(dto, user);
        if (StringUtils.hasText(dto.getPassword())) {
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
        }
        userMapper.updateById(user); // 乐观锁拦截器：SET version=version+1 WHERE id=? AND version=旧值
    }

    @Override
    public void delete(Long id) {
        requireUser(id);
        // 逻辑删除：BaseMapper.removeById → UPDATE sys_user SET deleted=1 WHERE id=?
        userMapper.deleteById(id);
    }

    private SysUser requireUser(Long id) {
        if (id == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "用户 id 不能为空");
        }
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        return user;
    }

    /** 用户名查重（排除自身）：与常配合 deleted=1 的行冲突也提示（普通索引方案见 V1 SQL 注释） */
    private void checkUsernameUnique(String username, Long excludeId) {
        if (!StringUtils.hasText(username)) {
            return;
        }
        Long count = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username)
                .ne(excludeId != null, SysUser::getId, excludeId));
        if (count != null && count > 0) {
            throw new BusinessException(ResultCode.USERNAME_EXISTS);
        }
    }
}
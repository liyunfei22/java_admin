package com.javaadmin.system.controller;

import com.javaadmin.api.dto.LoginLogDTO;
import com.javaadmin.api.dto.UserAuthDTO;
import com.javaadmin.core.result.R;
import com.javaadmin.system.entity.SysLoginLog;
import com.javaadmin.system.entity.SysUser;
import com.javaadmin.system.mapper.SysLoginLogMapper;
import com.javaadmin.system.mapper.SysUserMapper;
import com.javaadmin.system.service.PermissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashSet;

/**
 * 内部 RPC 接口（/rpc/**，SecurityConfig 白名单——服务间接口不要求 JWT）。
 * M3 起由 ms-auth 经 Feign 调用（契约在 ms-api），服务内部不再直连。
 * ⚠️ 安全提示：服务间信任依赖部署边界（业务服务不对外暴露端口），生产另加内网隔离/内部头校验。
 */
@Tag(name = "内部接口", description = "服务间 RPC（Feign 契约见 ms-api）")
@RestController
@RequestMapping("/rpc/user")
@RequiredArgsConstructor
public class UserRpcController {

    private final SysUserMapper userMapper;
    private final SysLoginLogMapper loginLogMapper;
    private final PermissionService permissionService;

    @Operation(summary = "按用户名取认证信息（含密码哈希，仅内部通道）")
    @GetMapping("/loadByUsername/{username}")
    public R<UserAuthDTO> loadByUsername(@PathVariable String username) {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        if (user == null) {
            return R.ok(null);
        }
        UserAuthDTO dto = new UserAuthDTO();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setPassword(user.getPassword());
        dto.setStatus(user.getStatus());
        dto.setRoles(new HashSet<>(permissionService.getRoleKeys(user.getId())));
        dto.setPerms(permissionService.getPerms(user.getId()));
        return R.ok(dto);
    }

    @Operation(summary = "登录日志落库（auth 委托）")
    @PostMapping("/login-log")
    public R<Void> saveLoginLog(@RequestBody LoginLogDTO dto) {
        SysLoginLog loginLog = new SysLoginLog();
        loginLog.setUsername(dto.getUsername());
        loginLog.setIp(dto.getIp());
        loginLog.setBrowser(dto.getBrowser());
        loginLog.setOs(dto.getOs());
        loginLog.setStatus(dto.getStatus());
        loginLog.setMsg(dto.getMsg());
        loginLog.setLoginTime(dto.getLoginTime());
        loginLogMapper.insert(loginLog);
        return R.ok();
    }
}
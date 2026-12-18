package com.javaadmin.system.controller;

import com.javaadmin.core.page.PageResult;
import com.javaadmin.core.result.R;
import com.javaadmin.system.dto.RoleAssignDTO;
import com.javaadmin.system.dto.SysUserDTO;
import com.javaadmin.system.service.RoleAssignService;
import com.javaadmin.system.service.SysUserService;
import com.javaadmin.system.vo.SysUserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 用户管理（M2 起全部接口受权限点保护，@PreAuthorize 与前端按钮 v-permi 同一套权限码）。
 */
@Tag(name = "用户管理", description = "系统用户 CRUD 与角色分配")
@RestController
@RequestMapping("/system/user")
@RequiredArgsConstructor
public class SysUserController {

    private final SysUserService userService;
    private final RoleAssignService roleAssignService;

    @Operation(summary = "分页查询用户")
    @PreAuthorize("hasAuthority('system:user:list')")
    @GetMapping("/page")
    public R<PageResult<SysUserVO>> page(@RequestParam(defaultValue = "1") long pageNum,
                                         @RequestParam(defaultValue = "10") long pageSize,
                                         @RequestParam(required = false) String username,
                                         @RequestParam(required = false) Integer status) {
        return R.ok(userService.page(pageNum, pageSize, username, status));
    }

    @Operation(summary = "用户详情")
    @PreAuthorize("hasAuthority('system:user:list')")
    @GetMapping("/{id}")
    public R<SysUserVO> getById(@PathVariable Long id) {
        return R.ok(userService.getById(id));
    }

    @Operation(summary = "用户已绑定角色 id（编辑回显）")
    @PreAuthorize("hasAuthority('system:user:list')")
    @GetMapping("/{id}/roles")
    public R<List<Long>> getUserRoleIds(@PathVariable Long id) {
        return R.ok(roleAssignService.getUserRoleIds(id));
    }

    @Operation(summary = "新增用户")
    @PreAuthorize("hasAuthority('system:user:add')")
    @PostMapping
    public R<Long> create(@Valid @RequestBody SysUserDTO dto) {
        return R.ok(userService.create(dto), "创建成功");
    }

    @Operation(summary = "修改用户")
    @PreAuthorize("hasAuthority('system:user:update')")
    @PutMapping
    public R<Void> update(@Valid @RequestBody SysUserDTO dto) {
        userService.update(dto);
        return R.ok();
    }

    @Operation(summary = "分配角色（覆盖式，权限缓存即时失效）")
    @PreAuthorize("hasAuthority('system:user:update')")
    @PutMapping("/{id}/roles")
    public R<Void> assignRoles(@PathVariable Long id, @Valid @RequestBody RoleAssignDTO dto) {
        dto.setUserId(id);
        roleAssignService.assignRoles(dto);
        return R.ok();
    }

    @Operation(summary = "删除用户（逻辑删除）")
    @PreAuthorize("hasAuthority('system:user:remove')")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return R.ok();
    }
}
package com.javaadmin.system.controller;

import com.javaadmin.core.page.PageResult;
import com.javaadmin.core.result.R;
import com.javaadmin.system.dto.SysRoleDTO;
import com.javaadmin.system.service.SysRoleService;
import com.javaadmin.system.vo.SysRoleVO;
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

@Tag(name = "角色管理", description = "RBAC 角色 CRUD（M3 起增加角色-菜单分配）")
@RestController
@RequestMapping("/system/role")
@RequiredArgsConstructor
public class SysRoleController {

    private final SysRoleService roleService;

    @Operation(summary = "分页查询角色")
    @PreAuthorize("hasAuthority('system:role:list')")
    @GetMapping("/page")
    public R<PageResult<SysRoleVO>> page(@RequestParam(defaultValue = "1") long pageNum,
                                         @RequestParam(defaultValue = "10") long pageSize,
                                         @RequestParam(required = false) String roleName,
                                         @RequestParam(required = false) Integer status) {
        return R.ok(roleService.page(pageNum, pageSize, roleName, status));
    }

    @Operation(summary = "角色详情")
    @PreAuthorize("hasAuthority('system:role:list')")
    @GetMapping("/{id}")
    public R<SysRoleVO> getById(@PathVariable Long id) {
        return R.ok(roleService.getById(id));
    }

    @Operation(summary = "新增角色")
    @PreAuthorize("hasAuthority('system:role:add')")
    @PostMapping
    public R<Long> create(@Valid @RequestBody SysRoleDTO dto) {
        return R.ok(roleService.create(dto), "创建成功");
    }

    @Operation(summary = "修改角色")
    @PreAuthorize("hasAuthority('system:role:update')")
    @PutMapping
    public R<Void> update(@Valid @RequestBody SysRoleDTO dto) {
        roleService.update(dto);
        return R.ok();
    }

    @Operation(summary = "删除角色")
    @PreAuthorize("hasAuthority('system:role:remove')")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        roleService.delete(id);
        return R.ok();
    }
}
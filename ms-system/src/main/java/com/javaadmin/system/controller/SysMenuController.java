package com.javaadmin.system.controller;

import com.javaadmin.core.result.R;
import com.javaadmin.system.dto.SysMenuDTO;
import com.javaadmin.system.service.SysMenuService;
import com.javaadmin.system.vo.SysMenuVO;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "菜单管理", description = "菜单/权限点 CRUD 与树（写操作会导致全量权限缓存失效）")
@RestController
@RequestMapping("/system/menu")
@RequiredArgsConstructor
public class SysMenuController {

    private final SysMenuService menuService;

    @Operation(summary = "菜单树")
    @PreAuthorize("hasAuthority('system:menu:list')")
    @GetMapping("/tree")
    public R<List<SysMenuVO>> tree() {
        return R.ok(menuService.tree());
    }

    @Operation(summary = "菜单详情")
    @PreAuthorize("hasAuthority('system:menu:list')")
    @GetMapping("/{id}")
    public R<SysMenuVO> getById(@PathVariable Long id) {
        return R.ok(menuService.getById(id));
    }

    @Operation(summary = "新增菜单")
    @PreAuthorize("hasAuthority('system:menu:add')")
    @PostMapping
    public R<Long> create(@Valid @RequestBody SysMenuDTO dto) {
        return R.ok(menuService.create(dto), "创建成功");
    }

    @Operation(summary = "修改菜单（全量权限缓存失效）")
    @PreAuthorize("hasAuthority('system:menu:update')")
    @PutMapping
    public R<Void> update(@Valid @RequestBody SysMenuDTO dto) {
        menuService.update(dto);
        return R.ok();
    }

    @Operation(summary = "删除菜单（有子节点时拒绝；权限缓存失效）")
    @PreAuthorize("hasAuthority('system:menu:remove')")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        menuService.delete(id);
        return R.ok();
    }
}
package com.javaadmin.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.javaadmin.core.constant.CommonConstants;
import com.javaadmin.core.exception.BusinessException;
import com.javaadmin.core.result.ResultCode;
import com.javaadmin.system.converter.SysMenuConverter;
import com.javaadmin.system.dto.SysMenuDTO;
import com.javaadmin.system.entity.SysMenu;
import com.javaadmin.system.mapper.SysMenuMapper;
import com.javaadmin.system.service.SysMenuService;
import com.javaadmin.system.vo.SysMenuVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 菜单服务。核心知识点：树构建——菜单表是 parent_id 自引用树，
 * 一次全量查询 + 内存中组装（先按 id 索引，再挂 children），避免逐节点 N+1 查询。
 */
@Service
@RequiredArgsConstructor
public class SysMenuServiceImpl implements SysMenuService {

    private final SysMenuMapper menuMapper;
    private final SysMenuConverter menuConverter;
    private final com.javaadmin.system.service.impl.PermissionServiceImpl permissionService;

    @Override
    public List<SysMenuVO> tree() {
        List<SysMenu> menus = menuMapper.selectList(new LambdaQueryWrapper<SysMenu>()
                .orderByAsc(SysMenu::getOrderNum));
        List<SysMenuVO> vos = menuConverter.toVOList(menus);

        // 一次遍历组装树：id → 节点 索引；parent 存在的挂到其 children，否则视为根
        java.util.Map<Long, SysMenuVO> index = new java.util.HashMap<>();
        for (SysMenuVO vo : vos) {
            index.put(vo.getId(), vo);
        }
        List<SysMenuVO> roots = new ArrayList<>();
        for (SysMenuVO vo : vos) {
            SysMenuVO parent = index.get(vo.getParentId());
            if (parent != null) {
                parent.getChildren().add(vo);
            } else {
                roots.add(vo);
            }
        }
        return roots;
    }

    @Override
    public SysMenuVO getById(Long id) {
        return menuConverter.toVO(requireMenu(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(SysMenuDTO dto) {
        SysMenu menu = menuConverter.toEntity(dto);
        if (menu.getMenuType() == null) {
            menu.setMenuType(CommonConstants.MENU_TYPE_MENU);
        }
        menuMapper.insert(menu);
        return menu.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(SysMenuDTO dto) {
        SysMenu menu = requireMenu(dto.getId());
        if (dto.getId().equals(dto.getParentId())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "父级菜单不能是自身");
        }
        SysMenu update = menuConverter.toEntity(dto);
        update.setId(menu.getId());
        menuMapper.updateById(update);
        // 菜单权限点变更 → 全量权限缓存失效（新权限码最迟下一请求生效）
        permissionService.invalidateAll();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        requireMenu(id);
        Long childCount = menuMapper.selectCount(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getParentId, id));
        if (childCount != null && childCount > 0) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "存在子菜单，不能删除");
        }
        menuMapper.deleteById(id);
        permissionService.invalidateAll();
    }

    private SysMenu requireMenu(Long id) {
        if (id == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "菜单 id 不能为空");
        }
        SysMenu menu = menuMapper.selectById(id);
        if (menu == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "菜单不存在");
        }
        return menu;
    }
}
package com.javaadmin.mybatis.handler;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 公共字段自动填充：对应 BaseEntity 上的 @TableField(fill = ...)。
 * 插入时填 createTime/updateTime/createBy/updateBy；更新时只更新 updateTime/updateBy。
 * <p>学什么：AOP 思想的 ORM 化——「插入前自动补时间」这类横切逻辑被框架接管，
 * 业务代码永远不会漏填；M2 接入登录上下文后，createBy/updateBy 从
 * SecurityContextHolder 取当前用户（本阶段先留空，数据库列允许 NULL）。
 */
@Component
public class AutoFillMetaObjectHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        LocalDateTime now = LocalDateTime.now();
        this.strictInsertFill(metaObject, "createTime", LocalDateTime.class, now);
        this.strictInsertFill(metaObject, "updateTime", LocalDateTime.class, now);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        this.strictUpdateFill(metaObject, "updateTime", LocalDateTime.class, LocalDateTime.now());
    }
}
package com.javaadmin.core.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 实体公共基类：所有业务表统一的字段约定（与 docs/architecture.md「数据库设计-公共约定」一一对应）。
 * <pre>
 *   id          雪花主键(ASSIGN_ID，分布式全局唯一，带时间序利于聚簇索引)
 *   create_time 创建时间（插入时由 MetaObjectHandler 自动填充）
 *   update_time 更新时间（插入/更新时自动填充）
 *   create_by   创建人 id（M2 接入登录用户上下文后自动填充）
 *   update_by   更新人 id
 *   deleted     逻辑删除标记（0 未删 / 1 已删；查询自动追加 WHERE deleted=0，删除自动变 UPDATE）
 *   version     乐观锁版本（update 自动 +1 且 WHERE version=旧值，冲突时影响行数为 0）
 * </pre>
 * 学什么：公共字段由基类+自动填充统一管理，专治「每个表都手写一遍 create_time 且一半表忘记填」的工程病。
 */
@Getter
@Setter
public abstract class BaseEntity implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;

    @TableLogic
    private Integer deleted;

    @Version
    private Integer version;
}
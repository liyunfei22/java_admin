package com.javaadmin.points.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.javaadmin.core.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 积分账户（points_account）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("points_account")
public class PointsAccount extends BaseEntity {

    private Long userId;

    /** 累计积分（单位：分，避免浮点） */
    private Long points;
}
package com.javaadmin.points.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.javaadmin.core.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 积分流水（points_log）：uk(order_no, change_type) 唯一索引 = 消费幂等的最后防线。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("points_log")
public class PointsLog extends BaseEntity {

    private Long userId;

    /** 1 下单积分 / 2 扣减 */
    private Integer changeType;

    private Long points;

    private String orderNo;

    private String remark;
}
package com.javaadmin.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.javaadmin.core.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单主表（order_master）。
 * 状态机：0待支付 → 10已支付 → 20已发货 → 30已完成；40已取消 / 50已退款（终态）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("order_master")
public class OrderMaster extends BaseEntity {

    /** 业务唯一键 */
    private String orderNo;

    private Long userId;

    private Long productId;

    private String productName;

    /** 下单时单价（快照，不随商品改价变动） */
    private BigDecimal price;

    private Integer quantity;

    private BigDecimal totalAmount;

    private Integer status;

    private LocalDateTime payTime;
}
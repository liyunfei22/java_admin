package com.javaadmin.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.javaadmin.core.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 订单明细（order_item）：商品快照（下单时价格不可变）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("order_item")
public class OrderItem extends BaseEntity {

    private Long orderId;
    private String orderNo;
    private Long productId;
    private String productName;
    private BigDecimal price;
    private Integer quantity;
}
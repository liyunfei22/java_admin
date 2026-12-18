package com.javaadmin.api.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 订单详情（points 消费事务消息时按 orderNo 回查）。
 */
@Data
public class OrderDetailDTO implements Serializable {

    private String orderNo;
    private Long userId;
    private BigDecimal totalAmount;

    /** 0待支付 10已支付 ... */
    private Integer status;
}
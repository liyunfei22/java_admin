package com.javaadmin.order.mq;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 订单创建消息体（order → points）：RocketMQ 事务消息的 payload。
 */
public record OrderCreatedMessage(String orderNo, Long userId, Long productId,
                                  String productName, BigDecimal price, Integer quantity)
        implements Serializable {

    public BigDecimal totalAmount() {
        return price.multiply(BigDecimal.valueOf(quantity));
    }
}
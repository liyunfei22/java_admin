package com.javaadmin.points.service;

/**
 * 积分服务（M4）：消费 RocketMQ 事务消息，幂等加积分。
 */
public interface PointsService {

    /**
     * 按订单加积分（幂等）：
     * 先经 Feign 回查订单详情（数据以订单为准，消息只带 orderNo），
     * 流水唯一索引 uk(order_no, change_type) 兜底重复投递/并发消费。
     * @return true=本次实际入账；false=重复消息（已处理过）
     */
    boolean addPointsByOrder(String orderNo);
}
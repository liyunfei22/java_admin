package com.javaadmin.order.service;

import com.javaadmin.order.dto.CreateOrderDTO;

/**
 * 订单服务（M4）：下单 = Seata 全局事务（落单+扣库存） + RocketMQ 事务消息（通知积分）。
 */
public interface OrderService {

    /** 下单入口（编排）：防重复提交 → 事务消息（half + 本地事务回调） → 返回订单号 */
    String createOrder(CreateOrderDTO dto, Long userId);

    /** 本地事务（@GlobalTransactional / TM）：落单 + 商品快照 + Feign 扣库存（RM） */
    String createOrderInner(String orderNo, CreateOrderDTO dto, Long userId);

    /** 事务消息回查（最终一致性补偿）：订单存在则 COMMIT 消息 */
    boolean orderExists(String orderNo);
}
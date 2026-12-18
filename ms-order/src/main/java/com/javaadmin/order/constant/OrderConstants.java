package com.javaadmin.order.constant;

/**
 * 订单状态机与 MQ 主题常量。
 */
public final class OrderConstants {

    private OrderConstants() {
    }

    /* ---------- 状态机 ---------- */
    public static final int STATUS_WAIT_PAY = 0;
    public static final int STATUS_PAID = 10;
    public static final int STATUS_SHIPPED = 20;
    public static final int STATUS_FINISHED = 30;
    public static final int STATUS_CANCELLED = 40;
    public static final int STATUS_REFUNDED = 50;

    /* ---------- RocketMQ 事务消息 ---------- */
    public static final String ORDER_TOPIC = "ORDER_TOPIC";
    public static final String ORDER_CREATED_TAG = "ORDER_CREATED";
}
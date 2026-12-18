package com.javaadmin.order.mq;

import com.javaadmin.order.service.OrderService;
import com.javaadmin.order.service.impl.OrderServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQTransactionListener;
import org.apache.rocketmq.spring.core.RocketMQLocalTransactionListener;
import org.apache.rocketmq.spring.core.RocketMQLocalTransactionState;
import org.springframework.messaging.Message;

/**
 * RocketMQ 事务消息监听器 —— 最终一致性的核心机制。
 * <pre>
 * executeLocalTransaction：half 消息已落 broker，此处执行「本地业务事务」：
 *   成功 → COMMIT_MESSAGE（消息对消费者可见，points 消费加积分）
 *   异常 → ROLLBACK_MESSAGE（消息被丢弃，消费方永远收不到）
 * checkLocalTransaction：本地事务执行后进程崩溃等异常场景，broker 回查时执行：
 *   订单存在 → 本地事务已提交 → COMMIT（补偿性确认）
 *   订单不存在 → 本地事务未生效 → ROLLBACK
 * 学到：事务消息 = 本地事务 + 消息投递的原子性由「回查机制」兜底，而非依赖分布式事务。
 * </pre>
 */
@Slf4j
@RequiredArgsConstructor
@RocketMQTransactionListener
public class OrderTxListener implements RocketMQLocalTransactionListener {

    private final OrderService orderService;

    @Override
    public RocketMQLocalTransactionState executeLocalTransaction(Message msg, Object arg) {
        OrderServiceImpl.OrderTxContext ctx = (OrderServiceImpl.OrderTxContext) arg;
        try {
            orderService.createOrderInner(ctx.orderNo(), ctx.dto(), ctx.userId());
            log.info("[事务消息] 本地事务成功，COMMIT 消息 orderNo={}", ctx.orderNo());
            return RocketMQLocalTransactionState.COMMIT;
        } catch (Exception e) {
            // 落单/扣库存失败：回滚消息（消费方不感知本次下单）
            log.warn("[事务消息] 本地事务失败，ROLLBACK 消息 orderNo={}, 原因={}",
                    ctx.orderNo(), e.getMessage());
            return RocketMQLocalTransactionState.ROLLBACK;
        }
    }

    @Override
    public RocketMQLocalTransactionState checkLocalTransaction(Message msg) {
        String body = String.valueOf(msg.getPayload());
        String orderNo = extractOrderNo(body);
        boolean exists = orderService.orderExists(orderNo);
        log.info("[事务消息] 回查 orderNo={} 订单存在={} → {}", orderNo, exists,
                exists ? "COMMIT" : "ROLLBACK");
        return exists
                ? RocketMQLocalTransactionState.COMMIT
                : RocketMQLocalTransactionState.ROLLBACK;
    }

    private String extractOrderNo(String body) {
        try {
            return cn.hutool.json.JSONUtil.parseObj(body).getStr("orderNo");
        } catch (Exception e) {
            return null;
        }
    }
}
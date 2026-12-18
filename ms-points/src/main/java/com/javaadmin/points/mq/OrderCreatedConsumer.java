package com.javaadmin.points.mq;

import cn.hutool.json.JSONUtil;
import com.javaadmin.points.service.PointsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

/**
 * 订单创建消息消费者（客户端消费确认 = 消费成功后 ack，失败自动重试）。
 * <pre>
 * 可靠性基调：
 * - 消费成功（哪怕幂等跳过）→ ack，消息出队
 * - 消费抛异常 → 未 ack，broker 按重试策略重新投递（默认 16 次渐增间隔）→ 死信
 * 幂等保证在 PointsService（查重 + 唯一索引双保险），重试/重复投递都不会重复入账。
 * </pre>
 */
@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(
        topic = "ORDER_TOPIC",
        consumerGroup = "points-consumer",
        selectorExpression = "ORDER_CREATED")
public class OrderCreatedConsumer implements RocketMQListener<String> {

    private final PointsService pointsService;

    @Override
    public void onMessage(String body) {
        String orderNo;
        try {
            orderNo = JSONUtil.parseObj(body).getStr("orderNo");
        } catch (Exception e) {
            log.error("[积分消费] 消息体解析失败 body={}", body, e);
            return; // 无法解析的消息 ack 丢弃（避免无限重试毒丸）
        }
        log.info("[积分消费] 收到订单创建消息 orderNo={}", orderNo);
        pointsService.addPointsByOrder(orderNo);
    }
}
package com.javaadmin.order.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.javaadmin.api.dto.ProductSnapshotDTO;
import com.javaadmin.api.dto.StockDeductDTO;
import com.javaadmin.api.feign.ProductRpcClient;
import com.javaadmin.core.exception.BusinessException;
import com.javaadmin.core.result.ResultCode;
import com.javaadmin.order.constant.OrderConstants;
import com.javaadmin.order.dto.CreateOrderDTO;
import com.javaadmin.order.entity.OrderItem;
import com.javaadmin.order.entity.OrderMaster;
import com.javaadmin.order.mapper.OrderItemMapper;
import com.javaadmin.order.mapper.OrderMasterMapper;
import com.javaadmin.order.mq.OrderCreatedMessage;
import com.javaadmin.order.service.OrderService;
import com.javaadmin.redis.constant.RedisKeys;
import com.javaadmin.redis.service.RedisService;
import io.seata.spring.annotation.GlobalTransactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.LocalTransactionState;
import org.apache.rocketmq.client.producer.TransactionSendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.concurrent.TimeUnit;

/**
 * 订单服务实现 —— M4 分布式双范式核心：
 * <pre>
 * 强一致（Seata AT）：createOrderInner 标注 @GlobalTransactional（TM），
 *   Feign 调 product（RM）扣库存；任一分支失败 → 全局回滚（undo_log 前镜像恢复）；
 * 最终一致（RocketMQ 事务消息）：half 消息 → 本地事务回调（落单成功才 COMMIT）
 *   → points 幂等消费加积分。
 * 一条链路同时学到两种事务范式——架构文档「关键设计决策 6」。
 * </pre>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderMasterMapper orderMasterMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductRpcClient productRpcClient;
    private final RedisService redisService;
    private final RocketMQTemplate rocketMQTemplate;

    @Override
    public String createOrder(CreateOrderDTO dto, Long userId) {
        // 1. 防重复提交（第一道闸）：SETNX 30s，重复请求直接拒绝
        String repeatKey = RedisKeys.LOCK_PREVENT_REPEAT + userId + ":order";
        if (!redisService.setIfAbsent(repeatKey, "1", 30, TimeUnit.SECONDS)) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "请勿重复提交订单");
        }

        // 2. 事务消息编排：先发 half 消息（对消费者不可见）→ 本地事务回调执行落单+扣库存
        //    ⚠️ TAG 必须用 destination 的 "topic:tag" 语法（"ORDER_TOPIC:ORDER_CREATED"）——
        //    spring header 的 TAGS 在 sendMessageInTransaction 路径不被转换（实测踩坑），
        //    消费端按 TAG 订阅，缺 TAG 的消息会被跳过且 offset 照常推进（无声失败）
        String orderNo = IdUtil.getSnowflakeNextIdStr();
        var payload = new OrderCreatedMessage(orderNo, userId, dto.getProductId(),
                null, null, dto.getQuantity());
        Message<String> message = MessageBuilder.withPayload(JSONUtil.toJsonStr(payload)).build();
        var args = new OrderTxContext(dto, userId, orderNo);

        TransactionSendResult sendResult = rocketMQTemplate.sendMessageInTransaction(
                OrderConstants.ORDER_TOPIC + ":" + OrderConstants.ORDER_CREATED_TAG, message, args);

        // 本地事务回滚了消息（落单失败），把失败原因带给调用方
        if (sendResult.getLocalTransactionState() == LocalTransactionState.ROLLBACK_MESSAGE) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "下单失败，已回滚");
        }
        return orderNo;
    }

    @Override
    @GlobalTransactional(name = "create-order-tx", rollbackFor = Exception.class)
    public String createOrderInner(String orderNo, CreateOrderDTO dto, Long userId) {
        // 1. 商品快照（下单时锁定价格，抗改价）
        var snapshotRpc = productRpcClient.snapshot(dto.getProductId());
        if (snapshotRpc == null || snapshotRpc.getCode() != ResultCode.SUCCESS.getCode()) {
            throw new BusinessException(snapshotRpc == null ? ResultCode.FAIL.getCode() : snapshotRpc.getCode(),
                    snapshotRpc == null ? "商品服务暂不可用" : snapshotRpc.getMsg());
        }
        ProductSnapshotDTO snapshot = snapshotRpc.getData();
        if (snapshot == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "商品不存在");
        }

        // 2. 落单（BRANCH-1：order_db 本地分支）
        BigDecimal total = snapshot.getPrice().multiply(BigDecimal.valueOf(dto.getQuantity()));
        OrderMaster order = new OrderMaster();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setProductId(snapshot.getId());
        order.setProductName(snapshot.getProductName());
        order.setPrice(snapshot.getPrice());
        order.setQuantity(dto.getQuantity());
        order.setTotalAmount(total);
        order.setStatus(OrderConstants.STATUS_WAIT_PAY);
        orderMasterMapper.insert(order);

        OrderItem item = new OrderItem();
        item.setOrderId(order.getId());
        item.setOrderNo(orderNo);
        item.setProductId(snapshot.getId());
        item.setProductName(snapshot.getProductName());
        item.setPrice(snapshot.getPrice());
        item.setQuantity(dto.getQuantity());
        orderItemMapper.insert(item);

        // 3. 扣库存（BRANCH-2：product RM，Feign 请求由 Seata 拦截自动纳入全局事务）
        StockDeductDTO deductDTO = new StockDeductDTO();
        deductDTO.setProductId(dto.getProductId());
        deductDTO.setQuantity(dto.getQuantity());
        var deductRpc = productRpcClient.deduct(deductDTO);
        if (deductRpc == null || deductRpc.getCode() != ResultCode.SUCCESS.getCode()) {
            throw new BusinessException(deductRpc == null ? ResultCode.FAIL.getCode() : deductRpc.getCode(),
                    deductRpc == null ? "商品服务暂不可用" : deductRpc.getMsg());
        }
        if (!Boolean.TRUE.equals(deductRpc.getData())) {
            // 库存不足：抛异常 → Seata 全局回滚（undo_log 恢复，订单与库存都不落）——M4 第一个故障观察点
            log.warn("[下单] 库存不足，触发全局回滚 orderNo={} productId={}", orderNo, dto.getProductId());
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "库存不足");
        }
        return orderNo;
    }

    @Override
    public boolean orderExists(String orderNo) {
        if (!StringUtils.hasText(orderNo)) {
            return false;
        }
        Long count = orderMasterMapper.selectCount(new LambdaQueryWrapper<OrderMaster>()
                .eq(OrderMaster::getOrderNo, orderNo));
        return count != null && count > 0;
    }

    /** 事务消息回调传递的上下文（本地事务执行与回查所需） */
    public record OrderTxContext(CreateOrderDTO dto, Long userId, String orderNo) {
    }
}
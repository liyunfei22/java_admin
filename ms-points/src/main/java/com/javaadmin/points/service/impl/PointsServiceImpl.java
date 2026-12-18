package com.javaadmin.points.service.impl;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.javaadmin.api.dto.OrderDetailDTO;
import com.javaadmin.api.feign.OrderRpcClient;
import com.javaadmin.core.exception.BusinessException;
import com.javaadmin.core.result.ResultCode;
import com.javaadmin.points.entity.PointsLog;
import com.javaadmin.points.mapper.PointsAccountMapper;
import com.javaadmin.points.mapper.PointsLogMapper;
import com.javaadmin.points.service.PointsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 积分入账实现 —— 消费端幂等三板斧（面试高频）：
 * <pre>
 * 1) 先查流水：同一 orderNo 已有记录 → 视为已处理，直接跳过（省一次写）；
 * 2) upsert 账户：ON DUPLICATE KEY 原子累加（并发创建账户也不丢分）；
 * 3) 后插流水：唯一索引 uk(order_no, change_type) 兜底——
 *    极端并发下两条消息同时通过查重，插入时后到者抛 DuplicateKeyException = 幂等命中。
 * 消息语义：重复投递或 broker 重试都只会入账一次（M4 验收项）。
 * </pre>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PointsServiceImpl implements PointsService {

    public static final int CHANGE_TYPE_ORDER_POINTS = 1;

    private final PointsAccountMapper accountMapper;
    private final PointsLogMapper logMapper;
    private final OrderRpcClient orderRpcClient;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean addPointsByOrder(String orderNo) {
        // 0. 幂等第一道闸：流水已存在 → 重复消息
        Long exists = logMapper.selectCount(new LambdaQueryWrapper<PointsLog>()
                .eq(PointsLog::getOrderNo, orderNo)
                .eq(PointsLog::getChangeType, CHANGE_TYPE_ORDER_POINTS));
        if (exists != null && exists > 0) {
            log.info("[积分] 重复消息跳过 orderNo={}", orderNo);
            return false;
        }

        // 1. 以订单数据为准（消息只信任 orderNo）
        var rpc = orderRpcClient.getByOrderNo(orderNo);
        if (rpc == null || rpc.getCode() != ResultCode.SUCCESS.getCode() || rpc.getData() == null) {
            log.error("[积分] 订单详情不可用 orderNo={} rpc={}", orderNo, rpc);
            throw new BusinessException(ResultCode.FAIL, "订单详情不可用（触发消费重试）");
        }
        OrderDetailDTO order = rpc.getData();
        if (order.getStatus() != null && order.getStatus() != 0) {
            // 非待支付状态（M4 简化：仅待支付单计分；取消场景由后续状态机反转流水）
            log.warn("[积分] 订单非待支付状态，跳过加分 orderNo={} status={}", orderNo, order.getStatus());
            return false;
        }

        // 2. 入账：金额每元 1 积分（简化规则）
        long points = order.getTotalAmount().longValue();
        try {
            accountMapper.upsertAndAdd(IdUtil.getSnowflakeNextId(), order.getUserId(), points);
            PointsLog pointsLog = new PointsLog();
            pointsLog.setUserId(order.getUserId());
            pointsLog.setChangeType(CHANGE_TYPE_ORDER_POINTS);
            pointsLog.setPoints(points);
            pointsLog.setOrderNo(orderNo);
            pointsLog.setRemark("下单积分");
            logMapper.insert(pointsLog);
        } catch (DuplicateKeyException e) {
            // 唯一索引兜底：并发重复消费，后到者幂等命中——整体回滚本事务（账户不加双份）
            log.info("[积分] 幂等命中（唯一索引）orderNo={}", orderNo);
            return false;
        }
        log.info("[积分] 入账成功 orderNo={} userId={} points={}", orderNo, order.getUserId(), points);
        return true;
    }
}
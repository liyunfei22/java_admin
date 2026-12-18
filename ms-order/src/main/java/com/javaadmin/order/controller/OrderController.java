package com.javaadmin.order.controller;

import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.javaadmin.core.result.R;
import com.javaadmin.order.dto.CreateOrderDTO;
import com.javaadmin.order.service.OrderService;
import com.javaadmin.security.context.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 下单接口（M4）：入口在网关 → order 服务。
 * Sentinel 限流：@SentinelResource("createOrder") 的 QPS 规则在 SentinelConfig 初始化。
 */
@Tag(name = "订单", description = "电商下单（M4）：Seata 全局事务 + RocketMQ 事务消息")
@RestController
@RequestMapping("/order")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @Operation(summary = "创建订单（事务消息编排：落单+扣库存+异步加积分）")
    @PostMapping("/create")
    @SentinelResource(value = "createOrder", blockHandler = "createOrderBlock")
    public R<Map<String, String>> create(@Valid @RequestBody CreateOrderDTO dto) {
        String orderNo = orderService.createOrder(dto, SecurityUtils.requireUserId());
        return R.ok(Map.of("orderNo", orderNo), "下单成功");
    }

    /** Sentinel 流控兜底：QPS 超限时的降级响应（参数签名需与目标方法匹配 + BlockException） */
    public R<Map<String, String>> createOrderBlock(@Valid CreateOrderDTO dto, BlockException e) {
        return R.failed(429, "请求过于频繁，请稍后重试");
    }
}
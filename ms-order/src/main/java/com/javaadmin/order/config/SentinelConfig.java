package com.javaadmin.order.config;

import com.alibaba.csp.sentinel.slots.block.RuleConstant;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRule;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRuleManager;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Sentinel 限流规则（M4 服务侧版本；网关级 FlowRule 扩展见 M5 说明）：
 * 下单接口单机 QPS 20 —— 超过直接 Blocked（返回 blockHandler 的响应），
 * 保护下游（product 库存扣减 / Seata 全局事务）不被突发流量打垮。
 * 规则挂接：OrderController.create 上的 @SentinelResource("createOrder")。
 */
@Configuration
public class SentinelConfig {

    @PostConstruct
    public void init() {
        FlowRule createOrderRule = new FlowRule();
        createOrderRule.setResource("createOrder");
        createOrderRule.setGrade(RuleConstant.FLOW_GRADE_QPS);
        createOrderRule.setCount(60);
        FlowRuleManager.loadRules(List.of(createOrderRule));
    }
}
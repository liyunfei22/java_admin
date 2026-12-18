package com.javaadmin.order.controller;

import com.javaadmin.api.dto.OrderDetailDTO;
import com.javaadmin.core.result.R;
import com.javaadmin.order.entity.OrderMaster;
import com.javaadmin.order.mapper.OrderMasterMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 订单详情 RPC（points 消费事务消息时回查）。内部接口不对外暴露（网关无 /rpc 路由）。
 */
@Tag(name = "内部接口", description = "订单 RPC")
@RestController
@RequestMapping("/rpc/order")
@RequiredArgsConstructor
public class OrderRpcController {

    private final OrderMasterMapper orderMasterMapper;

    @Operation(summary = "按订单号取订单详情")
    @GetMapping("/{orderNo}")
    public R<OrderDetailDTO> getByOrderNo(@PathVariable String orderNo) {
        OrderMaster order = orderMasterMapper.selectOne(new LambdaQueryWrapper<OrderMaster>()
                .eq(OrderMaster::getOrderNo, orderNo));
        if (order == null) {
            return R.ok(null);
        }
        OrderDetailDTO dto = new OrderDetailDTO();
        dto.setOrderNo(order.getOrderNo());
        dto.setUserId(order.getUserId());
        dto.setTotalAmount(order.getTotalAmount());
        dto.setStatus(order.getStatus());
        return R.ok(dto);
    }
}
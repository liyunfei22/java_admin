package com.javaadmin.api.feign;

import com.javaadmin.api.dto.OrderDetailDTO;
import com.javaadmin.core.result.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * 订单 RPC（points → order）：事务消息消费时按 orderNo 取订单详情。
 */
@FeignClient(name = "ms-order", contextId = "orderRpcClient", path = "/rpc/order",
        fallbackFactory = OrderRpcFallbackFactory.class)
public interface OrderRpcClient {

    @GetMapping("/{orderNo}")
    R<OrderDetailDTO> getByOrderNo(@PathVariable("orderNo") String orderNo);
}
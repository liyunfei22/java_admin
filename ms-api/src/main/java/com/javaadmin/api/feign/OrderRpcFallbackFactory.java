package com.javaadmin.api.feign;

import com.javaadmin.core.result.R;
import com.javaadmin.core.result.ResultCode;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Component
public class OrderRpcFallbackFactory implements FallbackFactory<OrderRpcClient> {

    @Override
    public OrderRpcClient create(Throwable cause) {
        return new OrderRpcClient() {
            @Override
            public R<com.javaadmin.api.dto.OrderDetailDTO> getByOrderNo(String orderNo) {
                return R.failed(ResultCode.FAIL.getCode(), "订单服务暂不可用");
            }
        };
    }
}
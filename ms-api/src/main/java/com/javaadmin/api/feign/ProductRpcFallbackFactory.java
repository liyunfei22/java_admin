package com.javaadmin.api.feign;

import com.javaadmin.api.dto.ProductSnapshotDTO;
import com.javaadmin.core.result.R;
import com.javaadmin.core.result.ResultCode;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * 商品 RPC 降级：把库存扣减视为「未知结果」——由 Seata 全局回滚兜底（TM 侧失败即整体回滚），
 * 比盲目返回成功/失败更安全。
 */
@Component
public class ProductRpcFallbackFactory implements FallbackFactory<ProductRpcClient> {

    @Override
    public ProductRpcClient create(Throwable cause) {
        return new ProductRpcClient() {
            @Override
            public R<Boolean> deduct(com.javaadmin.api.dto.StockDeductDTO dto) {
                return R.failed(ResultCode.FAIL.getCode(), "商品服务暂不可用（库存扣减已由全局事务回滚兜底）");
            }

            @Override
            public R<ProductSnapshotDTO> snapshot(Long productId) {
                return R.failed(ResultCode.FAIL.getCode(), "商品服务暂不可用");
            }
        };
    }
}
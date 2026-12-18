package com.javaadmin.api.feign;

import com.javaadmin.api.dto.ProductSnapshotDTO;
import com.javaadmin.api.dto.StockDeductDTO;
import com.javaadmin.core.result.R;
import jakarta.validation.Valid;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 商品库存 RPC（order → product）：扣减参与 Seata 全局事务（RM 分支）。
 * fallbackFactory 见同包 UserRpcFallbackFactory 如出一辙的降级模式。
 */
@FeignClient(name = "ms-product", contextId = "productRpcClient", path = "/rpc/product",
        fallbackFactory = ProductRpcFallbackFactory.class)
public interface ProductRpcClient {

    /**
     * 扣库存（原子 SQL 防超卖 + 乐观锁）。
     * 成功 data=true；库存不足/商品不存在 data=false（业务失败，非降级）。
     */
    @PostMapping("/deduct")
    R<Boolean> deduct(@Valid @RequestBody StockDeductDTO dto);

    /** 商品快照（下单时落 order_item） */
    @GetMapping("/{id}/snapshot")
    R<ProductSnapshotDTO> snapshot(@PathVariable("id") Long productId);
}
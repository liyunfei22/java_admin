package com.javaadmin.product.controller;

import com.javaadmin.api.dto.ProductSnapshotDTO;
import com.javaadmin.api.dto.StockDeductDTO;
import com.javaadmin.core.result.R;
import com.javaadmin.product.entity.ProductInfo;
import com.javaadmin.product.mapper.ProductInfoMapper;
import com.javaadmin.product.service.ProductStockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 内部库存 RPC（order → product）：参与 Seata 全局事务（RM 分支）。
 * 注意：deduct 的结果语义——
 *   业务失败（库存不足）返回 data=false + code=200（order 侧据此抛异常触发全局回滚）；
 *   服务级故障由 ProductRpcFallbackFactory 降级。
 */
@Tag(name = "内部接口", description = "库存 RPC（Feign 契约见 ms-api）")
@RestController
@RequestMapping("/rpc/product")
@RequiredArgsConstructor
public class ProductRpcController {

    private final ProductStockService productStockService;
    private final ProductInfoMapper productInfoMapper;

    @Operation(summary = "扣减库存（原子 SQL 防超卖）")
    @PostMapping("/deduct")
    public R<Boolean> deduct(@Valid @RequestBody StockDeductDTO dto) {
        return R.ok(productStockService.deduct(dto.getProductId(), dto.getQuantity(), null));
    }

    @Operation(summary = "商品快照（下单落 order_item 用）")
    @GetMapping("/{id}/snapshot")
    public R<ProductSnapshotDTO> snapshot(@PathVariable Long id) {
        ProductInfo info = productInfoMapper.selectById(id);
        if (info == null) {
            return R.ok(null);
        }
        ProductSnapshotDTO dto = new ProductSnapshotDTO();
        dto.setId(info.getId());
        dto.setProductCode(info.getProductCode());
        dto.setProductName(info.getProductName());
        dto.setPrice(info.getPrice());
        return R.ok(dto);
    }
}
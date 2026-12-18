package com.javaadmin.product.controller;

import com.javaadmin.core.result.R;
import com.javaadmin.product.service.ProductStockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

/**
 * 商品管理（管理端）。
 */
@Tag(name = "商品管理", description = "商品与库存（M4）")
@RestController
@RequestMapping("/product")
@RequiredArgsConstructor
public class ProductController {

    private final ProductStockService productStockService;

    @Operation(summary = "创建商品（含初始库存）")
    // 登录即可（商品管理权限点 M6 挂菜单时补充）
    @PostMapping("/create")
    public R<Long> create(@RequestParam String productCode,
                          @RequestParam String productName,
                          @RequestParam BigDecimal price,
                          @RequestParam(defaultValue = "100") Integer initialStock) {
        return R.ok(productStockService.createProduct(productCode, productName, price, initialStock), "创建成功");
    }

    @Operation(summary = "商品库存详情")
    @GetMapping("/{id}/stock")
    public R<Object> stockDetail(@PathVariable Long id) {
        return R.ok(productStockService.stockDetail(id));
    }

    @Operation(summary = "商品分页")
    @GetMapping("/page")
    public R<Object> page(@RequestParam(defaultValue = "1") long pageNum,
                          @RequestParam(defaultValue = "10") long pageSize) {
        return R.ok(productStockService.pageProducts(pageNum, pageSize));
    }
}
package com.javaadmin.product.service;

import com.javaadmin.product.entity.ProductInfo;
import com.javaadmin.product.entity.ProductStock;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 商品库存服务（M4）。
 */
public interface ProductStockService {

    /** 创建商品（含初始库存）——事务内完成商品+库存+流水 */
    Long createProduct(String productCode, String productName, BigDecimal price, Integer initialStock);

    /** 原子扣减库存（防超卖主防线；Seata AT 下作为 RM 分支自动纳入全局事务） */
    boolean deduct(Long productId, Integer quantity, String orderNo);

    /** 库存查询（供商品详情/管理） */
    Map<String, Object> stockDetail(Long productId);

    /** 商品分页（管理端） */
    Object pageProducts(long pageNum, long pageSize);
}
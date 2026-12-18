package com.javaadmin.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.javaadmin.core.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 库存（product_stock）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("product_stock")
public class ProductStock extends BaseEntity {

    private Long productId;

    /** 可用库存 */
    private Integer stock;

    /** 冻结库存（预留） */
    private Integer frozenStock;
}
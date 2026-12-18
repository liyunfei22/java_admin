package com.javaadmin.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.javaadmin.core.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 商品（product_info）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("product_info")
public class ProductInfo extends BaseEntity {

    private String productCode;

    private String productName;

    /** 售价 */
    private BigDecimal price;

    /** 0 上架 / 1 下架 */
    private Integer status;
}
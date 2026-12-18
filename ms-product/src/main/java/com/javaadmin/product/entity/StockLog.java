package com.javaadmin.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.javaadmin.core.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 库存流水（stock_log）：只追加，审计与对账用。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("stock_log")
public class StockLog extends BaseEntity {

    private Long productId;

    /** 1 入库 / 2 扣减 / 3 回补 */
    private Integer changeType;

    private Integer quantity;

    private String orderNo;

    private String remark;
}
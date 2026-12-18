package com.javaadmin.api.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 商品快照（下单时落 order_item，价格不可变）。
 */
@Data
public class ProductSnapshotDTO implements Serializable {

    private Long id;
    private String productCode;
    private String productName;

    /** 下单时售价（快照） */
    private BigDecimal price;
}
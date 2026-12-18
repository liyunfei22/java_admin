package com.javaadmin.product;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 商品/库存服务入口（M4）：商品 CRUD、原子扣库存（防超卖）、Seata RM 分支。
 */
@SpringBootApplication(scanBasePackages = "com.javaadmin")
@MapperScan("com.javaadmin.product.mapper")
public class ProductApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProductApplication.class, args);
    }
}
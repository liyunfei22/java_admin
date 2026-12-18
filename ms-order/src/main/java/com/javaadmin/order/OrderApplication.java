package com.javaadmin.order;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 订单服务入口（M4）：下单主流程、Seata TM（@GlobalTransactional）、
 * RocketMQ 事务消息（落单成功 → 通知积分服务最终一致）。
 */
@SpringBootApplication(scanBasePackages = "com.javaadmin")
@MapperScan("com.javaadmin.order.mapper")
@EnableFeignClients(basePackages = "com.javaadmin.api.feign")
public class OrderApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderApplication.class, args);
    }
}
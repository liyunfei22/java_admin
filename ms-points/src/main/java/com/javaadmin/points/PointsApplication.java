package com.javaadmin.points;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 积分服务入口（M4）：消费 RocketMQ 事务消息，幂等加积分（最终一致性消费端）。
 */
@SpringBootApplication(scanBasePackages = "com.javaadmin")
@MapperScan("com.javaadmin.points.mapper")
@EnableFeignClients(basePackages = "com.javaadmin.api.feign")
public class PointsApplication {

    public static void main(String[] args) {
        SpringApplication.run(PointsApplication.class, args);
    }
}
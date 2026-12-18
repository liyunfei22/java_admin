package com.javaadmin.system;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 系统服务入口：RBAC 五表管理（用户/角色/菜单/部门/字典）、操作日志、
 * 动态菜单接口、内部接口 /rpc/user（供 auth 登录查用户、全服务加载权限）。
 * scanBasePackages=com.javaadmin：将 common 模块(@Configuration/@Component)
 * 的全局异常/MyBatis/Redis/Jackson 配置纳入扫描（所有服务统一写法）。
 */
@SpringBootApplication(scanBasePackages = "com.javaadmin")
@MapperScan("com.javaadmin.system.mapper")
public class SystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(SystemApplication.class, args);
    }
}
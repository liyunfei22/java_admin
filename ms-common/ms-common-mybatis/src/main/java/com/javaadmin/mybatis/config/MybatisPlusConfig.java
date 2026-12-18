package com.javaadmin.mybatis.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 拦截器链。
 * <pre>
 * PaginationInnerInterceptor  分页插件：Page&lt;T&gt; 参数 + SELECT 自动拼接 LIMIT（无它分页会查出全表！）
 * OptimisticLockerInnerInterceptor 乐观锁插件：UPDATE 自动追加 SET version=version+1 WHERE version=旧
 * </pre>
 * 学什么：MyBatis-Plus 的「插件=拦截器链」机制（Interceptor → 动态改变 SQL），
 * 也是之后分库分表/数据权限插件（ShardingSphere/若依数据权限）的实现底座。
 * 注意：各插件顺序有讲究，乐观锁/分页类必须按官方推荐顺序添加。
 */
@Configuration
public class MybatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
        return interceptor;
    }
}
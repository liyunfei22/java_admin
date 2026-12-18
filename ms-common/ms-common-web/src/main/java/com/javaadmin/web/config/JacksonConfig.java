package com.javaadmin.web.config;

import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Jackson 全局序列化规范。
 * <pre>
 * 1) Long/long → String：雪花 id 是 19 位数字，超过 JS Number 安全整数(2^53-1)，
 *    前端不转字符串会精度丢失（id 末位变 0 的经典 bug）——所以全局转字符串。
 * 2) LocalDateTime → "yyyy-MM-dd HH:mm:ss"：对前端更友好；字段级 @JsonFormat 可覆盖。
 * </pre>
 * 学什么：「跨语言精度」是后端最容易忽略的暗坑——Long 在 Java 是 8 字节，在 JS 里装不下，
 * 这是面试高频八股，也是真实线上事故。
 */
@Configuration
public class JacksonConfig {

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer jacksonCustomizer() {
        return builder -> {
            // 注意：ToStringSerializer 是“无处理类型”的序列化器，只能用 SimpleModule 注册，
            // builder.serializers() 只接受带泛型类型的（直接传会抛 Unknown handled type）
            SimpleModule module = new SimpleModule();
            module.addSerializer(Long.class, ToStringSerializer.instance);
            module.addSerializer(Long.TYPE, ToStringSerializer.instance);
            builder.modules(module);
            builder.simpleDateFormat("yyyy-MM-dd HH:mm:ss");
            builder.serializerByType(LocalDateTime.class,
                    new com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer(
                            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        };
    }
}
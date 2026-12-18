package com.javaadmin.auth.controller;

import com.javaadmin.core.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Nacos 配置热更新演示接口（M3 验收项）：
 * 修改 Nacos 中 common.yaml 的 javaadmin.demo.note 值 → 本接口即时返回新值（无需重启）。
 * 原理：@RefreshScope + spring.config.import 的 RefreshScope bean 在配置变更事件后重建。
 */
@Tag(name = "配置演示", description = "Nacos 配置中心热更新演示（M3 验收）")
@RestController
@RequestMapping("/auth")
@RefreshScope
public class DemoConfigController {

    @Value("${javaadmin.demo.note:初次加载}")
    private String demoNote;

    @Operation(summary = "读取 Nacos 配置（改 common.yaml 后刷新此接口可见变化）")
    @GetMapping("/demo-config")
    public R<Map<String, String>> demoConfig() {
        return R.ok(Map.of("demoNote", demoNote));
    }
}
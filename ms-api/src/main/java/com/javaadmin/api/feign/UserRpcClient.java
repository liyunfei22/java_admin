package com.javaadmin.api.feign;

import com.javaadmin.api.dto.LoginLogDTO;
import com.javaadmin.api.dto.UserAuthDTO;
import com.javaadmin.core.result.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 用户认证信息 RPC（auth → system）：
 * M3 关键点——服务间调用契约集中在 ms-api，调用方（auth）只依赖接口不依赖实现；
 * @FeignClient(name="ms-system") 经 Nacos 服务发现路由到真实实例（lb://ms-system）。
 * fallbackFactory 由调用方实现（Sentinel 熔断降级，见 ms-auth 的 UserRpcFallbackFactory）。
 */
@FeignClient(name = "ms-system", contextId = "userRpcClient", path = "/rpc/user",
        fallbackFactory = UserRpcFallbackFactory.class)
public interface UserRpcClient {

    /** 按用户名取认证信息（含密码哈希，仅内部通道） */
    @GetMapping("/loadByUsername/{username}")
    R<UserAuthDTO> loadByUsername(@PathVariable("username") String username);

    /** 登录日志落库（auth 无库，委托 system） */
    @PostMapping("/login-log")
    R<Void> saveLoginLog(@RequestBody LoginLogDTO dto);
}
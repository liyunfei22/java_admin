package com.javaadmin.api.feign;

import com.javaadmin.api.dto.UserAuthDTO;
import com.javaadmin.core.result.R;
import com.javaadmin.core.result.ResultCode;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * 用户 RPC 降级工厂（Sentinel 熔断/网络故障时兜底）：
 * 返回「服务不可用」业务响应，调用方据此给出友好提示（登录失败 → 用户服务暂不可用）。
 * 类放 ms-api 与接口同模块（@FeignClient 的 fallbackFactory 是类字面量，编译期必须可解析）；
 * ⚠️ 必须是 Spring bean（Feign + Sentinel 集成按 bean 查找），由调用方的包扫描拾取。
 */
@Component
public class UserRpcFallbackFactory implements FallbackFactory<UserRpcClient> {

    @Override
    public UserRpcClient create(Throwable cause) {
        return new UserRpcClient() {
            @Override
            public R<UserAuthDTO> loadByUsername(String username) {
                return R.failed(ResultCode.FAIL.getCode(), "认证依赖的用户服务暂不可用，请稍后重试");
            }

            @Override
            public R<Void> saveLoginLog(com.javaadmin.api.dto.LoginLogDTO dto) {
                return R.failed(ResultCode.FAIL.getCode(), "登录日志服务暂不可用");
            }
        };
    }
}
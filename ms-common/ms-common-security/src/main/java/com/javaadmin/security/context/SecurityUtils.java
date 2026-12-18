package com.javaadmin.security.context;

import com.javaadmin.core.exception.BusinessException;
import com.javaadmin.core.result.ResultCode;
import com.javaadmin.security.model.LoginUser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 当前登录用户取用工具（Service 层拿当前操作人/校验身份用）。
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    /** 获取当前登录用户（未认证/认证类型不符时返回 null） */
    public static LoginUser getLoginUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return null;
        }
        return authentication.getPrincipal() instanceof LoginUser loginUser ? loginUser : null;
    }

    /** 获取当前用户 id（业务 SQL 强制带 user_id 防水平越权的取值入口） */
    public static Long getUserId() {
        LoginUser loginUser = getLoginUser();
        return loginUser == null ? null : loginUser.getId();
    }

    /** 强取当前用户 id：内部处理必填身份时用，未登录直接抛 401 */
    public static Long requireUserId() {
        Long userId = getUserId();
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return userId;
    }
}
package com.javaadmin.core.constant;

/**
 * 跨模块公共常量。
 * <p>学什么：常量集中 + 见名知意（而非散落魔法数字），是多人协作代码的第一道体检项。
 */
public final class CommonConstants {

    private CommonConstants() {
    }

    /** 系统内置超管角色标识（M2 登录鉴权用） */
    public static final String ROLE_ADMIN = "admin";

    /** 用户状态 */
    public static final int USER_STATUS_NORMAL = 0;
    public static final int USER_STATUS_DISABLED = 1;

    /** 菜单类型：1 目录 / 2 菜单 / 3 按钮 */
    public static final int MENU_TYPE_DIR = 1;
    public static final int MENU_TYPE_MENU = 2;
    public static final int MENU_TYPE_BUTTON = 3;
}
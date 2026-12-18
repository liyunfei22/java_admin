-- ============================================================
-- V1: 系统库(sys_db)初始表结构（RBAC 五表 + 字典 + 日志）
-- 里程碑 M1 · Flyway 迁移脚本规范：
--   1) 增量式：只增不删改已发布脚本；后续变更一律新建 V2__*.sql
--   2) 唯一性校验：flyway_schema_history 表记录已执行(checksum)，篡改历史脚本会启动报错
-- 设计权衡（与 docs/architecture.md 的偏差说明）：
--   逻辑删除×业务唯一键：官方复合方案为 (username, deleted) 且删除时 deleted=id，
--   但 MyBatis-Plus @TableLogic 全局固定写 deleted=1，与 per-row 删除值不兼容，
--   故本方案改用「普通索引 + Service 层查询查重（排除已删行）」，语义等价更简单。
-- ============================================================

-- ---------------- 用户 ----------------
CREATE TABLE sys_user (
    id          BIGINT       NOT NULL COMMENT '主键(雪花)',
    username    VARCHAR(50)  NOT NULL COMMENT '登录名',
    password    VARCHAR(100) NOT NULL COMMENT '密码(BCrypt)',
    nickname    VARCHAR(50)  DEFAULT NULL COMMENT '昵称',
    email       VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    phone       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    status      TINYINT      NOT NULL DEFAULT 0 COMMENT '状态 0正常 1禁用',
    dept_id     BIGINT       DEFAULT NULL COMMENT '部门id(预留)',
    create_time DATETIME(3)  DEFAULT NULL COMMENT '创建时间',
    update_time DATETIME(3)  DEFAULT NULL COMMENT '更新时间',
    create_by   BIGINT       DEFAULT NULL COMMENT '创建人',
    update_by   BIGINT       DEFAULT NULL COMMENT '更新人',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除 0未删 1已删',
    version     INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
    PRIMARY KEY (id),
    KEY idx_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '系统用户';

-- ---------------- 角色 ----------------
CREATE TABLE sys_role (
    id          BIGINT       NOT NULL COMMENT '主键',
    role_name   VARCHAR(50)  NOT NULL COMMENT '角色名称',
    role_key    VARCHAR(50)  NOT NULL COMMENT '角色标识(如 admin)',
    sort        INT          NOT NULL DEFAULT 0 COMMENT '显示顺序',
    data_scope  TINYINT      NOT NULL DEFAULT 1 COMMENT '数据权限 1全部 2本部门及以下 3本部门 4仅本人',
    status      TINYINT      NOT NULL DEFAULT 0 COMMENT '状态 0正常 1停用',
    remark      VARCHAR(255) DEFAULT NULL COMMENT '备注',
    create_time DATETIME(3)  DEFAULT NULL,
    update_time DATETIME(3)  DEFAULT NULL,
    create_by   BIGINT       DEFAULT NULL,
    update_by   BIGINT       DEFAULT NULL,
    deleted     TINYINT      NOT NULL DEFAULT 0,
    version     INT          NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_role_key (role_key)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '角色';

-- ---------------- 菜单/权限点 ----------------
CREATE TABLE sys_menu (
    id          BIGINT       NOT NULL COMMENT '主键',
    parent_id   BIGINT       NOT NULL DEFAULT 0 COMMENT '父菜单id(根为0)',
    menu_name   VARCHAR(50)  NOT NULL COMMENT '菜单名称',
    menu_type   TINYINT      NOT NULL COMMENT '类型 1目录 2菜单 3按钮',
    path        VARCHAR(200) DEFAULT NULL COMMENT '路由地址',
    component   VARCHAR(255) DEFAULT NULL COMMENT '前端组件路径',
    perms       VARCHAR(100) DEFAULT NULL COMMENT '权限标识(如 system:user:list，M2 授权用)',
    icon        VARCHAR(100) DEFAULT NULL COMMENT '图标',
    order_num   INT          NOT NULL DEFAULT 0 COMMENT '排序',
    visible     TINYINT      NOT NULL DEFAULT 0 COMMENT '是否可见 0可见 1隐藏',
    status      TINYINT      NOT NULL DEFAULT 0 COMMENT '状态 0正常 1停用',
    create_time DATETIME(3)  DEFAULT NULL,
    update_time DATETIME(3)  DEFAULT NULL,
    create_by   BIGINT       DEFAULT NULL,
    update_by   BIGINT       DEFAULT NULL,
    deleted     TINYINT      NOT NULL DEFAULT 0,
    version     INT          NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_parent_id (parent_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '菜单与权限点';

-- ---------------- 用户-角色 关联 ----------------
CREATE TABLE sys_user_role (
    id       BIGINT NOT NULL COMMENT '主键',
    user_id  BIGINT NOT NULL COMMENT '用户id',
    role_id  BIGINT NOT NULL COMMENT '角色id',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_role (user_id, role_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户角色关联';

-- ---------------- 角色-菜单 关联 ----------------
CREATE TABLE sys_role_menu (
    id       BIGINT NOT NULL COMMENT '主键',
    role_id  BIGINT NOT NULL COMMENT '角色id',
    menu_id  BIGINT NOT NULL COMMENT '菜单id',
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_menu (role_id, menu_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '角色菜单关联';

-- ---------------- 字典类型 ----------------
CREATE TABLE sys_dict_type (
    id          BIGINT       NOT NULL COMMENT '主键',
    dict_name   VARCHAR(100) NOT NULL COMMENT '字典名称',
    dict_type   VARCHAR(100) NOT NULL COMMENT '字典类型(如 sys_user_status)',
    status      TINYINT      NOT NULL DEFAULT 0 COMMENT '状态 0正常 1停用',
    remark      VARCHAR(255) DEFAULT NULL,
    create_time DATETIME(3)  DEFAULT NULL,
    update_time DATETIME(3)  DEFAULT NULL,
    create_by   BIGINT       DEFAULT NULL,
    update_by   BIGINT       DEFAULT NULL,
    deleted     TINYINT      NOT NULL DEFAULT 0,
    version     INT          NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_dict_type (dict_type)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '字典类型';

-- ---------------- 字典数据 ----------------
CREATE TABLE sys_dict_data (
    id          BIGINT       NOT NULL COMMENT '主键',
    dict_type   VARCHAR(100) NOT NULL COMMENT '所属字典类型',
    dict_label  VARCHAR(100) NOT NULL COMMENT '字典标签(展示值)',
    dict_value  VARCHAR(100) NOT NULL COMMENT '字典键值(存储值)',
    sort        INT          NOT NULL DEFAULT 0 COMMENT '排序',
    status      TINYINT      NOT NULL DEFAULT 0,
    remark      VARCHAR(255) DEFAULT NULL,
    create_time DATETIME(3)  DEFAULT NULL,
    update_time DATETIME(3)  DEFAULT NULL,
    create_by   BIGINT       DEFAULT NULL,
    update_by   BIGINT       DEFAULT NULL,
    deleted     TINYINT      NOT NULL DEFAULT 0,
    version     INT          NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_dict_type (dict_type)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '字典数据';

-- ---------------- 登录日志(M2) ----------------
CREATE TABLE sys_login_log (
    id          BIGINT       NOT NULL COMMENT '主键',
    username    VARCHAR(50)  NOT NULL COMMENT '登录账号',
    ip          VARCHAR(50)  DEFAULT NULL COMMENT '登录ip',
    browser     VARCHAR(100) DEFAULT NULL COMMENT '浏览器',
    os          VARCHAR(100) DEFAULT NULL COMMENT '操作系统',
    status      TINYINT      NOT NULL COMMENT '登录状态 0成功 1失败',
    msg         VARCHAR(255) DEFAULT NULL COMMENT '提示消息',
    login_time  DATETIME     NOT NULL COMMENT '登录时间',
    create_time DATETIME(3)  DEFAULT NULL,
    update_time DATETIME(3)  DEFAULT NULL,
    create_by   BIGINT       DEFAULT NULL,
    update_by   BIGINT       DEFAULT NULL,
    deleted     TINYINT      NOT NULL DEFAULT 0,
    version     INT          NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_login_time (login_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '登录日志';

-- ---------------- 操作日志(M2) ----------------
CREATE TABLE sys_oper_log (
    id             BIGINT       NOT NULL COMMENT '主键',
    module         VARCHAR(50)  DEFAULT NULL COMMENT '模块名',
    description    VARCHAR(255) DEFAULT NULL COMMENT '操作描述',
    request_method VARCHAR(10)  DEFAULT NULL COMMENT 'HTTP方法',
    request_url    VARCHAR(255) DEFAULT NULL COMMENT '请求地址',
    request_params TEXT         DEFAULT NULL COMMENT '请求参数',
    operator_name  VARCHAR(50)  DEFAULT NULL COMMENT '操作人',
    operator_id    BIGINT       DEFAULT NULL COMMENT '操作人id',
    ip             VARCHAR(50)  DEFAULT NULL COMMENT 'ip',
    status         TINYINT      NOT NULL DEFAULT 0 COMMENT '操作状态 0成功 1失败',
    error_msg      TEXT         DEFAULT NULL COMMENT '异常信息',
    oper_time      DATETIME     NOT NULL COMMENT '操作时间',
    create_time    DATETIME(3)  DEFAULT NULL,
    update_time    DATETIME(3)  DEFAULT NULL,
    create_by      BIGINT       DEFAULT NULL,
    update_by      BIGINT       DEFAULT NULL,
    deleted        TINYINT      NOT NULL DEFAULT 0,
    version        INT          NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_oper_time (oper_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '操作日志';
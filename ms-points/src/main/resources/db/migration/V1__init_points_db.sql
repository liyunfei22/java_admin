-- ============================================================
-- V1: 积分库(points_db) —— M4
-- 幂等核心：points_log 的 uk(order_no, change_type) 唯一索引（重复投递/并发消费的最后防线）
-- ============================================================

CREATE TABLE points_account (
    id          BIGINT   NOT NULL COMMENT '主键',
    user_id     BIGINT   NOT NULL COMMENT '用户id',
    points      BIGINT   NOT NULL DEFAULT 0 COMMENT '累计积分(存"分")',
    create_time DATETIME(3) DEFAULT NULL,
    update_time DATETIME(3) DEFAULT NULL,
    create_by   BIGINT   DEFAULT NULL,
    update_by   BIGINT   DEFAULT NULL,
    deleted     TINYINT  NOT NULL DEFAULT 0,
    version     INT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_id (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '积分账户';

CREATE TABLE points_log (
    id          BIGINT        NOT NULL COMMENT '主键',
    user_id     BIGINT        NOT NULL COMMENT '用户id',
    change_type TINYINT       NOT NULL COMMENT '1下单积分 2消费扣减',
    points      BIGINT        NOT NULL COMMENT '变动值',
    order_no    VARCHAR(50)   DEFAULT NULL COMMENT '关联订单号',
    remark      VARCHAR(255)  DEFAULT NULL,
    create_time DATETIME(3)   DEFAULT NULL,
    update_time DATETIME(3)   DEFAULT NULL,
    create_by   BIGINT        DEFAULT NULL,
    update_by   BIGINT        DEFAULT NULL,
    deleted     TINYINT       NOT NULL DEFAULT 0,
    version     INT           NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_change (order_no, change_type),
    KEY idx_user_id (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '积分流水(幂等依托)';

-- Seata AT undo_log（官方 DDL）
CREATE TABLE undo_log (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    branch_id     BIGINT       NOT NULL,
    xid           VARCHAR(128) NOT NULL,
    context       VARCHAR(128) NOT NULL,
    rollback_info LONGBLOB     NOT NULL,
    log_status    INT          NOT NULL,
    log_created   DATETIME     NOT NULL,
    log_modified  DATETIME     NOT NULL,
    ext           VARCHAR(100) DEFAULT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY ux_undo_log (xid, branch_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'Seata AT 事务回滚日志';
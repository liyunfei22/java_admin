-- ============================================================
-- V1: 订单库(order_db) —— M4
-- ============================================================

CREATE TABLE order_master (
    id            BIGINT        NOT NULL COMMENT '主键(雪花)',
    order_no      VARCHAR(50)   NOT NULL COMMENT '订单号(业务唯一键)',
    user_id       BIGINT        NOT NULL COMMENT '下单用户',
    product_id    BIGINT        NOT NULL COMMENT '商品id',
    product_name  VARCHAR(100)  NOT NULL COMMENT '商品名(下单快照)',
    price         DECIMAL(12,2) NOT NULL COMMENT '下单时单价(快照)',
    quantity      INT           NOT NULL COMMENT '数量',
    total_amount  DECIMAL(12,2) NOT NULL COMMENT '实付总额',
    status        TINYINT       NOT NULL DEFAULT 0 COMMENT '0待支付 10已支付 20已发货 30已完成 40已取消 50已退款',
    pay_time      DATETIME(3)   DEFAULT NULL,
    create_time   DATETIME(3)   DEFAULT NULL,
    update_time   DATETIME(3)   DEFAULT NULL,
    create_by     BIGINT        DEFAULT NULL,
    update_by     BIGINT        DEFAULT NULL,
    deleted       TINYINT       NOT NULL DEFAULT 0,
    version       INT           NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_user_id (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '订单主表';

CREATE TABLE order_item (
    id           BIGINT        NOT NULL COMMENT '主键',
    order_id     BIGINT        NOT NULL COMMENT '订单id',
    order_no     VARCHAR(50)   NOT NULL COMMENT '订单号',
    product_id   BIGINT        NOT NULL COMMENT '商品id',
    product_name VARCHAR(100)  NOT NULL,
    price        DECIMAL(12,2) NOT NULL COMMENT '下单快照价',
    quantity     INT           NOT NULL,
    create_time  DATETIME(3)   DEFAULT NULL,
    update_time  DATETIME(3)   DEFAULT NULL,
    create_by    BIGINT        DEFAULT NULL,
    update_by    BIGINT        DEFAULT NULL,
    deleted      TINYINT       NOT NULL DEFAULT 0,
    version      INT           NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_order_id (order_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '订单明细(快照)';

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
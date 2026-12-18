-- ============================================================
-- V1: 商品库(product_db) —— M4
-- 防超卖核心设计：product_stock 的扣减走「原子 SQL + 乐观锁」（见 StockMapper.deductStock）
-- ============================================================

CREATE TABLE product_info (
    id          BIGINT        NOT NULL COMMENT '主键(雪花)',
    product_code VARCHAR(50)  NOT NULL COMMENT '商品编码',
    product_name VARCHAR(100) NOT NULL COMMENT '商品名称',
    price        DECIMAL(12,2) NOT NULL COMMENT '售价',
    status       TINYINT      NOT NULL DEFAULT 0 COMMENT '0上架 1下架',
    create_time  DATETIME(3)  DEFAULT NULL,
    update_time  DATETIME(3)  DEFAULT NULL,
    create_by    BIGINT       DEFAULT NULL,
    update_by    BIGINT       DEFAULT NULL,
    deleted      TINYINT      NOT NULL DEFAULT 0,
    version      INT          NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_product_code (product_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '商品';

CREATE TABLE product_stock (
    id           BIGINT   NOT NULL COMMENT '主键',
    product_id   BIGINT   NOT NULL COMMENT '商品id',
    stock        INT      NOT NULL DEFAULT 0 COMMENT '可用库存',
    frozen_stock INT      NOT NULL DEFAULT 0 COMMENT '冻结库存(预留)',
    version      INT      NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
    create_time  DATETIME(3) DEFAULT NULL,
    update_time  DATETIME(3) DEFAULT NULL,
    create_by    BIGINT   DEFAULT NULL,
    update_by    BIGINT   DEFAULT NULL,
    deleted      TINYINT  NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_product_id (product_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '库存';

CREATE TABLE stock_log (
    id          BIGINT        NOT NULL COMMENT '主键',
    product_id  BIGINT        NOT NULL COMMENT '商品id',
    change_type TINYINT       NOT NULL COMMENT '1入库 2扣减 3回补',
    quantity    INT           NOT NULL COMMENT '变动数量(正数)',
    order_no    VARCHAR(50)   DEFAULT NULL COMMENT '关联订单号',
    remark      VARCHAR(255)  DEFAULT NULL,
    create_time DATETIME(3)   DEFAULT NULL,
    update_time DATETIME(3)   DEFAULT NULL,
    create_by   BIGINT        DEFAULT NULL,
    update_by   BIGINT        DEFAULT NULL,
    deleted     TINYINT       NOT NULL DEFAULT 0,
    version     INT           NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_product_time (product_id, create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '库存流水(只追加)';

-- Seata AT 模式 undo_log（官方 DDL）：每个参与分布式事务的业务库都需要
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
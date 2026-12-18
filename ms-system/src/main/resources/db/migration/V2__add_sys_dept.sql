-- V2: 部门表（数据权限 ancetors 祖级链的基础；M2 数据权限使用）
CREATE TABLE sys_dept (
    id          BIGINT       NOT NULL COMMENT '主键',
    parent_id   BIGINT       NOT NULL DEFAULT 0 COMMENT '父部门id(根为0)',
    ancestors   VARCHAR(500) NOT NULL DEFAULT '' COMMENT '祖级链(如 0,100,101) 便于“本部门及以下”查询',
    dept_name   VARCHAR(50)  NOT NULL COMMENT '部门名称',
    order_num   INT          NOT NULL DEFAULT 0 COMMENT '排序',
    status      TINYINT      NOT NULL DEFAULT 0 COMMENT '状态 0正常 1停用',
    create_time DATETIME(3)  DEFAULT NULL,
    update_time DATETIME(3)  DEFAULT NULL,
    create_by   BIGINT       DEFAULT NULL,
    update_by   BIGINT       DEFAULT NULL,
    deleted     TINYINT      NOT NULL DEFAULT 0,
    version     INT          NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_parent_id (parent_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '部门';

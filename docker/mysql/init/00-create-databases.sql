-- 首次初始化建库（MySQL 8.4，容器 /docker-entrypoint-initdb.d 只执行一次）
-- 业务库与 Seata undo_log 的关系：每个业务库各建一张 undo_log（官方 DDL，M4 时由 Flyway 迁移脚本维护）
CREATE DATABASE IF NOT EXISTS sys_db    DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS order_db  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS product_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS points_db  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
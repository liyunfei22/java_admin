# java-admin — Java 企业级教学项目

> 通过亲手实现一个企业级项目，系统掌握 2026 年主流 Java Web 技术栈。

## 技术栈一览

| 领域 | 选型 |
|---|---|
| 语言/构建 | JDK 21 · Maven 3.9（多模块 + BOM） |
| 框架 | Spring Boot 3.5 · Spring Cloud 2025.0 · Spring Cloud Alibaba 2025.0.0.0 |
| 微服务 | Nacos（注册+配置中心）· Spring Cloud Gateway · OpenFeign |
| 数据 | MySQL 8.4 · MyBatis-Plus · Flyway |
| 缓存/锁 | Redis 7.4 · Redisson |
| 安全 | Spring Security 6 · JWT(RS256 双 token) · RBAC |
| 分布式 | Seata AT 分布式事务 · RocketMQ 5.x · Sentinel 限流熔断 |
| 可观测 | Micrometer Tracing + Zipkin |
| 交付 | Docker 多阶段镜像 · docker compose 一键全栈 |
| 前端 | Vue3 + Vite + Element Plus + Pinia（admin-web） |

## 服务架构

```
浏览器 Vue3 管理端(admin-web, 8086) ───/api───▶ Gateway(8089)
                                                ▼
        ms-auth(8081)  ms-system(8082)  ms-order(8083)  ms-product(8084)  ms-points(8085)
```

- **ms-auth**：验证码/登录/登出/刷新/踢人/JWT 签发（零库服务）
- **ms-system**：RBAC 五表管理/动态菜单/内部用户接口（sys_db）
- **ms-order**：下单主流程 / Seata 事务管理器（order_db）
- **ms-product**：商品/库存扣减（product_db）
- **ms-points**：消费 RocketMQ 幂等加积分（points_db）
- 中间件：MySQL · Redis · Nacos · Seata · RocketMQ · MinIO · Zipkin（docker compose）

## 实施里程碑（详见 [docs/architecture.md](docs/architecture.md)）

| 阶段 | 内容 | 预计 |
|---|---|---|
| M0 | docker compose 拉齐基础设施 | 0.5~1 天 |
| M1 | 工程骨架 + common 五件套 + system CRUD + Flyway + Knife4j | 5~7 天 |
| M2 | 登录 + JWT + Security + RBAC + Redis | 7~9 天 |
| M2.5 | Vue3 前端骨架 + 登录页 + 管理页 | 3~4 天 |
| M3 | 拆分 auth + Nacos + Gateway + Feign | 4~6 天 |
| M4 | 电商全链路：Seata + RocketMQ 事务消息 + 防超卖 + Sentinel + Zipkin | 7~10 天 |
| M5 | 多阶段镜像 + 一键部署 + 监控 | 3~4 天 |
| M6 | 前端收尾 + MinIO 上传 + xxl-job(可选) | 5~8 天 |

## 快速开始（M0）

```bash
# 拉齐基础设施（MySQL/Redis/Nacos/Zipkin；MinIO 镜像源阻塞暂缓，见 docs/architecture.md 待确认项④）
./up.sh
# 访问
#   Nacos 控制台 http://localhost:8848/nacos    （nacos/nacos）
#   Zipkin       http://localhost:9411
#   MySQL        localhost:3307 root/root123456（3306 被本机 java-pro 占用，已错开）
#   Redis        localhost:6380                （6379 被本机 java-pro 占用，已错开）
```

## 文档

- **[架构方案](docs/architecture.md)**：总体架构、版本矩阵、数据库/Redis 设计、认证 RBAC、分布式方案、里程碑、常见坑
- `docker/`：基础设施编排与初始化脚本
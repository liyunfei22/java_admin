# Java 企业级教学项目 — 架构方案

> 版本 v1.0（2026-10-12）。本文件是项目的架构基线文档：任何架构级改动请先更新本文件再动代码。
>
> 来源：由并行架构设计面板产出（7 切面设计 + 2 个联网版本核实 agent），版本冲突取保守稳定，未核实项在「待确认项」统一标注。

## 目标

从零构建企业级 Java 教学项目，分阶段亲手实现，系统掌握 2026 年主流 Java Web 技术栈：

- **必学核心**：Spring Boot、微服务（Spring Cloud Alibaba）、MySQL、Redis、登录认证、RBAC、Docker
- **进阶演示**：Seata 分布式事务 · RocketMQ 事务消息 · Sentinel 限流熔断 · 链路追踪 · 缓存一致性
- **业务载体**：电商下单（下单 → 扣库存 → 加积分）

## 总体架构

```
浏览器 Vue3 管理端(admin-web, 8086:80 nginx) ── /api ──▶ Gateway(8080)
  路由 lb:// + 白名单放行 + RS256 验签 + 查 Redis 会话 + 注入 X-User-Id/X-Username/X-Jti + Sentinel 限流
                                        ▼
   ┌──────────┬───────────┬───────────┬────────────┬───────────┐
 ms-auth(8081) ms-system(8082) ms-order(8083) ms-product(8084) ms-points(8085)
 登录/验证码/     RBAC 五表管理     下单主流程      商品/库存       消费 MQ 加积分
 JWT 签发/登出    动态菜单/getInfo    Feign 查用户    扣库存(乐观锁   (幂等: 唯一索引)
   ▲ Feign ───────┘                 +Redisson 锁)
   └── Redis 会话/权限缓存 ◀── 全服务懒加载
   ms-order: @GlobalTransactional(Seata TM) → Feign 调 product(RM) 扣库存
             → RocketMQ 事务消息(TAG=ORDER_CREATED) → ms-points 消费
 -------------------------------------------------------------------------
 MySQL(3307 错开): sys_db / order_db / product_db / points_db（各建 undo_log）
 Redis(6379) │ Nacos(8848/9848/9849: 注册+配置) │ Seata(8091/7091)
 RocketMQ(9876+10911) │ MinIO(9000/9001) │ Zipkin(9411) │ Prometheus/Grafana(M5 可选)
```

**安全边界**：业务服务容器内统一 8080 且不映射宿主端口（仅网关出网）。

## 技术栈与版本矩阵

版本规则：父 POM 三 BOM `boot → spring-cloud → spring-cloud-alibaba` 顺序 import；下表为需显式声明的例外版本。
**变更多个版本时保持官方兼容表整行平移**（spring.io + GitHub alibaba/spring-cloud-alibaba wiki「版本说明」）。

| 技术 | 版本 | 要点 |
|---|---|---|
| JDK / Maven | Temurin 21 / 3.9.16 | 本机已装 |
| Spring Boot | **3.5.16** | 不用 4.x：SCA 官方表仅标 Boot 4.0.x、中文资料少 |
| Spring Cloud | **2025.0.3** (Northfields) | 与 Boot 3.5 成套 |
| Spring Cloud Alibaba | **2025.0.0.0** | 官方矩阵：2025.0.x ↔ SC 2025.0.x ↔ Boot 3.5.x |
| Nacos Server | **2.5.4** | client 随 SCA 为 3.1.1，兼容性见待确认① |
| Gateway/Feign/Sentinel | 随 SCA BOM | 不写版本 |
| MyBatis-Plus | **3.5.17** `mybatis-plus-spring-boot3-starter` | 勿用 `-boot-starter`（非 Boot3 坐标） |
| MySQL / Redis | 8.4.11 / 7.4.11 镜像 | |
| Redisson | **3.52.0** | 保守 3.x 末版（4.x JDK 基线未核实） |
| Spring Security + jjwt | 随 BOM / **0.13.0** | RS256 双 token |
| Seata | **2.0.0**（client starter + server 镜像同版） | Central+镜像最高可用 |
| RocketMQ | 镜像 5.5.0 + starter 2.3.6 | 5.x proxy 模式 |
| MapStruct / Hutool / easy-captcha | 1.6.3 / 5.8.48 / 1.6.2 | 纯 AWT 验证码 |
| Knife4j + springdoc | ~~4.5.0 + 2.9.1~~ → **裸 springdoc 2.9.1** | 实测 knife4j 4.5.0 与 springdoc 2.9.x 不兼容（返回类型 List→Set 的 NoSuchMethodError，2026-10-14）；用原生 swagger-ui |
| Flyway / Micrometer Tracing | 随 BOM（11.7.2 / 1.5.12） | 必须另加 `flyway-mysql` |
| Zipkin / MinIO | 3.6.1 / quay.io RELEASE.2025-10-15T17-29-55Z | pin 写死 |
| Lombok | 随 BOM（≥1.18.30） | JDK21 硬门槛 |

## Maven 工程结构

每个服务的包结构同构：`controller(DTO入VO出) → service → mapper`，entity 不外传，MapStruct 转换。

```
java_admin/
├── pom.xml                        # 父 POM：JDK21 + 三 BOM import + 例外版本统一
├── ms-common/                     # 纯 jar 无启动类
│   ├── ms-common-core/            # R/ResultCode/全局异常体系/常量/BaseEntity
│   ├── ms-common-redis/           # RedisTemplate 序列化/Redisson/分布式锁工具
│   ├── ms-common-security/        # JWT 工具/HeaderUserAuthenticationFilter/登录用户上下文/Feign 透传
│   ├── ms-common-mybatis/         # 分页/乐观锁/逻辑删除/自动填充 MetaObjectHandler
│   └── ms-common-web/             # @RestControllerAdvice/Jackson(Long→String/LocalDateTime)
├── ms-api/                        # Feign 接口 + 跨服 DTO（UserAuthDTO/StockDeductDTO/ProductSnapshotDTO）
├── ms-gateway/  ms-auth/  ms-system/  ms-order/  ms-product/  ms-points/
├── admin-web/                     # Vue3+Vite+Element Plus+Pinia
├── docker/  mysql/init/*.sql  nacos/config/*.yaml + init-config.sh  rocketmq/broker.conf
└── docker-compose.yml  docker-compose.app.yml  up.sh
```

### common 模块取舍（不过度工程的边界）

- R/ResultCode/异常体系放 core；Redis/安全/MyBatis/Web 各自独立，服务按需引用。
- 不引入 starter 聚合（Services 用哪个引哪个，依赖关系显式）。
- 分页/乐观锁/逻辑删除用 MyBatis-Plus 原生能力，不二次封装。

## 服务与端口

| 服务 | 宿:容 | 职责 | DB |
|---|---|---|---|
| gateway | **8089**:8080 | 路由/验签/注头/CORS/限流（8080 被 java-pro-gateway 占用，已错开） | 无 |
| ms-auth | 8081:8080 | 验证码/登录/登出/刷新/踢人/JWT 签发 | 无（Redis+登录日志走 system） |
| ms-system | 8082:8080 | RBAC 五表/动态菜单/内部接口 /rpc/user | sys_db |
| ms-order | 8083:8080 | 下单/Seata TM/发 MQ 事务消息 | order_db |
| ms-product | 8084:8080 | 商品缓存/乐观锁+Redisson 扣库存 | product_db |
| ms-points | 8085:8080 | 消费 MQ 幂等加积分 | points_db |
| frontend | 8086:80 | nginx 托管 dist + /api 反代 gateway | 无 |

服务入口：网关 **8089**（8080 被 java-pro-gateway 占用已错开）｜中间件端口：MySQL **3307**（本机 3306 被 java-pro 占用已错开）｜Redis **6380**（同因错开）｜Nacos 8848/9848/9849｜Seata 8091+7091(console)｜RocketMQ namesrv 9876 + broker 10911/10909｜MinIO 9000/9001（M6 恢复，源阻塞见待确认项④）｜Zipkin 9411｜Sentinel console 8858(M5)。

## 数据库设计

### 公共约定

- 全部库表 `utf8mb4` + InnoDB；连接串带 `characterEncoding=utf8` 与 MySQL 8 时区设置
- 主键：MyBatis-Plus 雪花 `IdType.ASSIGN_ID`（BIGINT）；业务唯一性用唯一键表达（username/order_no/product_code）
- 公共字段（BaseEntity 继承 + MetaObjectHandler 自动填充）：`create_time/update_time DATETIME(3)`、`create_by/update_by`、`deleted`（逻辑删除）、`version`（乐观锁）
- 金额一律 `DECIMAL(12,2)`（积分用 BIGINT 存"分"）
- **逻辑删除 × 唯一索引**：复合唯一键 `(业务字段, deleted)`，删除时写 `deleted=主键id`

> ⚠️ 实现偏差（M1 已记录，Flyway V1 SQL 亦注明）：MyBatis-Plus `@TableLogic` 全局固定写 `deleted=1`，与「删除时写 deleted=id」的复合唯一键方案不兼容，故 M1 改用**普通索引 + Service 层查重（排除已删行）**，语义等价且更简单；复合唯一键方案保留为进阶档案（若依等项目的做法）。

### 表清单

| 库.表 | 用途 | 关键字段要点 |
|---|---|---|
| sys_db.sys_user | 用户 | uk(username,deleted)；password=BCrypt；status/dept_id |
| sys_db.sys_role | 角色 | uk(role_key,deleted)；data_scope 数据权限；admin=超管 |
| sys_db.sys_menu | 菜单/权限点 | menu_type 1目录/2页面/3按钮；perms 权限码；parent_id 树 |
| sys_db.sys_user_role / sys_role_menu | N:M 关联 | 复合主键 |
| sys_db.sys_dept | 部门树 | ancestors 祖级链（本部门及以下数据权限） |
| sys_db.sys_dict_type / sys_dict_data | 字典 | uk(dict_type,deleted) |
| sys_db.sys_login_log / sys_oper_log | 审计 | idx_login_time/oper_time，按天归档 |
| order_db.order_master | 订单 | uk(order_no)；状态机 0待付/10已付/20已发/30完成/40取消/50退款 |
| order_db.order_item | 商品快照 | idx_order_id；price 下单时快照 |
| product_db.product_info | 商品 | uk(product_code,deleted) |
| product_db.product_stock | 库存 | uk(product_id)；stock 可用+frozen_stock；version 乐观锁 |
| product_db.stock_log | 只追加流水 | idx(product_id,create_time) |
| points_db.points_account | 积分账户 | uk(user_id)；BIGINT 存"分" |
| points_db.points_log | 积分流水 | **uk(order_no,change_type)** 消费幂等 |
| order/product/points 各一 | undo_log | Seata AT 官方 DDL 同库建 |

Flyway：每个业务服务管理自己库的迁移脚本（`db/migration/V1__init.sql` 等），只碰自己的库。

## Redis 键空间

| key | type | TTL | 用途 |
|---|---|---|---|
| captcha:code:{uuid} | S | 5min | 验证码，校验即 DEL |
| login:fail:{username}:{ip} | S(INCR) | 15min | 失败≥5 锁 30min |
| login:session:{jti} | S | =access 30min | 会话白名单，登出/踢人=DEL，网关判 401 |
| login:refresh:{rtJti} | S | 7d | refresh 有效性，旋转式 |
| login:uid:{userId} | SET | — | 踢人/顶号/改密全端下线 |
| auth:perms:{userId} | SET | 12h | 权限缓存，变更 DEL，miss 懒加载 |
| auth:menus:{userId} | S(JSON) | 12h | 动态菜单树 |
| dict:{dictType} | H | 1h | 字典 |
| product:detail:{id} | S(JSON) | 30min | Cache-Aside+延迟双删(1s) |
| lock:prevent:repeat:{uid}:{scene} | NX EX | — | 防重复提交，下单第一道闸 |
| idempotent:order:{orderNo} | NX EX | 24h | MQ 消费去重 + 幂等键 |
| lock:stock:{productId} / lock:job:{jobName} | Redisson | 持锁期 | 扣库存教学演示/定时任务抢占 |

**原则**：Redis 只放三类——可重建读缓存、强一致会话态、锁与幂等键；库存判定以 DB 为准，缓存一律可删后重建。

## 认证与 RBAC

- **登录时序**：GET /auth/captcha（uuid 存 Redis）→ POST /auth/login（校验验证码即 DEL → INCR 失败计数 → Feign 调 system `/rpc/user/loadByUsername` 拿 BCrypt 哈希 → 比对 → 签发双 token → 写 Redis 会话/refresh/uid 集合 → 异步登录日志）；失败统一"用户名或密码错误"防枚举。
- **双 token**：access 30min（Authorization: Bearer）+ refresh 7d 旋转式（仅 /auth/refresh 用）；RS256：auth 持私钥签发、仅 gateway 持公钥验签；payload 只放 sub/uid/username/jti/iat/exp，**不放权限**；解析强制校验 alg 白名单防算法混淆。
- **登出**=删会话键；**踢人/顶号**=system 调 auth 按 login:uid 清会话；**改权限**=DEL auth:perms:{userId}，最迟 1 请求生效。
- **Gateway**：白名单（login/captcha/refresh/actuator）放行 → 验签+查会话 → 注入 X-User-Id/X-Username/X-Jti 并剥离客户端伪造头；**只认证不授权**。
- **服务内链**（ms-common-security 模板）：STATELESS + HeaderUserAuthenticationFilter（读头建 SecurityContext，authorities 从 Redis 权限缓存懒加载，miss 则 Feign system 加载）+ `@PreAuthorize("hasAuthority('system:user:list')")` + 401/403 统一 JSON；业务服务信任网关注入的头，水平越权在业务 SQL 强制带 user_id。
- **动态菜单**：GET /system/user/me/routes 返回菜单树+perms → Vue `router.addRoute` + v-permi 指令；admin 角色直接全量 perms 免查关联表。数据权限：dept+ancestors 查询过滤，首版不抽象策略类。

## 分布式方案

- **Seata AT（强一致）**：`@GlobalTransactional`（TM=order）内含本地落单 + Feign 扣库存（RM=product）；失败全局回滚；三业务库各建 undo_log；**库存不足是第一个教学故障点**（刻意制造回滚、观察 undo_log 前镜像）。
- **RocketMQ 事务消息（最终一致）**：order 发 half message → 本地事务回调（REQUIRES_NEW 查订单，已创建则 COMMIT）→ points 幂等消费（唯一索引 uk(order_no,change_type) + SETNX）；重试→死信可在 dashboard 观察。一次下单同时学两种事务范式。
- **防超卖三层**：防重复提交/幂等键 → **原子 SQL `UPDATE ... SET stock=stock-#{n},version=version+1 WHERE product_id=? AND stock>=#{n}`（主防线）** → 超时关单定时任务补偿；Redisson 锁仅作并发教学演示（50 线程压测，去锁复跑看超卖）。
- **Sentinel**：网关 /auth/login 单机 QPS 20 限流；服务接口流控+熔断，Feign fallback 统一返回 STOCK_BUSY 触发全局回滚。
- **链路追踪**：Micrometer Tracing(brave) + Zipkin，traceId 入 logback MDC，采样 1.0（M5 后 0.1）。
- **分布式 ID**：MP 雪花 ASSIGN_ID 零配置；Jackson 全局 Long→String 防 JS 精度丢失。
- **配置中心**：spring.config.import 拉 Nacos（弃 bootstrap.yml）；@RefreshScope 热更新演示。
- **服务间通信**：内部接口只走 ms-api 模块定义（Feign），用户身份走网关注入头透传。

## Docker 交付

- **Dockerfile（M5）**：多阶段 `maven:3.9-eclipse-temurin-21` 构建 → `eclipse-temurin:21-jre` 非 root 运行；依赖层在前、源码层在后（改码秒级重建）；JVM `-XX:MaxRAMPercentage=75`；HEALTHCHECK 用 actuator probes。前端：node:22 构建 → nginx:alpine + /api 反代 gateway。
- **compose**：infra（mysql:8.4.11、redis:7.4.11、nacos-server:v2.5.4、seataio/seata-server:2.0.0、rocketmq 5.5.0 三容器 namesrv+broker+proxy、minio、zipkin:3.6.1）+ app（6 服务 + frontend）+ 可选 prometheus/grafana。
- **启动链路（up.sh）**：build → up mysql/redis/nacos/zipkin/minio 等健康（nacos readiness + mysqladmin ping）→ `init-config.sh` 幂等灌 Nacos 配置（common.yaml + 每服务 yaml）→ up seata/rocketmq → 业务服务 → frontend。
- **Nacos 配置**（M3）：每服务 `spring.config.import: nacos:{svc}.yaml,nacos:common.yaml`；RocketMQ broker 必须配 `brokerIP1=宿主可达 IP`。
- **监控日志（M5）**：每服务同模板 logback-spring.xml 滚动文件（含 traceId），logs volume 挂载；actuator probes + /actuator/prometheus。

## 里程碑 M0 - M6

> 预期总周期 6~9 周（每天 2~3 小时）；M2 与 M4 是重心。每期独立验收；M3 前不碰 Seata/RocketMQ 原理，先跑通再原理。

| 阶段 | 目标与知识点 | 验收标准 |
|---|---|---|
| M0（0.5~1天） ✅ | docker compose 起全部中间件；镜像/卷/网络/healthcheck | ps 全 healthy；Nacos(8848)/Zipkin(9411)/MinIO(9001) 可开；redis PONG |
| M1（5~7天） ✅ | 父 pom 三 BOM + common 五件套 + system CRUD + Flyway + Knife4j；Maven 多模块/BOM | mvn package 过；swagger-ui 可调分页；写错 V2 迁移报错回滚修好 |
| M2（7~9天） ✅ | 登录→JWT→Security→RBAC→Redis（单服务内完成）；Security6 链/JWT/缓存三问 | 登录返回 token；错 5 次锁定；401/403；改角色重登菜单变化 |
| M2.5（3~4天） | 前端骨架+登录页+用户/角色/菜单三页（先直连 8081）；Vue3/Pinia/动态路由 | 双角色登录看到不同菜单 |
| M3（4~6天） ✅ | 拆 auth；Nacos 注册+配置中心+热更新；Gateway 路由/过滤器；Feign+降级 | 统一 8089 登录调通；改配置不重启生效；kill system 有降级提示 |
| M4（7~10天） ✅ | order+product+points 全链路：Seata/RocketMQ 事务消息/防超卖/Sentinel/Zipkin | 20 并发不超卖；库存不足全局回滚；重复投递幂等；Zipkin 有 trace；Sentinel 429 |
| M5（3~4天） | 多阶段镜像+compose.app 一键起+监控(可选)+日志规划 | up -d --build 全 healthy；经 8080 完整下单；down/up 数据仍在 |
| M6（5~8天） | 前端收尾(订单/商品页)+MinIO 预签名上传+xxl-job(可选) | 订单列表见 M4 数据；MinIO 看到文件；超时关单生效 |

## 常见坑（Top 12）

| 坑 | 症状 | 解法 |
|---|---|---|
| SCA×Boot 版本错配 | 启动 NoSuchMethodError/netty/jackson | 三件套按官方 wiki 矩阵成套，勿混搭 |
| MyBatis-Plus starter 选错 | Mapper 注入失败 | 用 `mybatis-plus-spring-boot3-starter` |
| Nacos 9848 未映射 | 注册成功但服务发现失败 | 映射 9848/9849；server/client 同系 gRPC |
| Seata 坐标/版本错 | 运行期静默不生效、回滚不触发 | starter 与 server 同 2.0.0；undo_log 官方 DDL 勿省列 |
| RocketMQ 容器网络 | SendDefault call timeout | brokerIP1=宿主 IP；暴露 9876/10911；5.x 走 proxy |
| Flyway 缺方言模块 | Unsupported Database: MySQL | 显式加 `flyway-mysql` |
| Lombok<1.18.30 | javac processor 初始化失败 | ≥1.18.30（JDK21 硬性） |
| JWT 密钥过短/alg 混淆 | WeakKeyException | HS256≥32 字节；RS256 用公钥验签；解析校验 alg 白名单 |
| Security6 旧写法 | 编译挂/全 401/CSRF 403 | lambda DSL + addFilterBefore + @EnableMethodSecurity |
| MySQL 时区 | 时间差 8h | TZ=Asia/Shanghai + serverTimezone（+ 号写 %2B） |
| Long 精度丢失 | 前端 ID 末位变 0 | Jackson 全局 Long→String |
| 逻辑删除×唯一索引 | 删后重名违反约束 | 复合唯一键 `(username,deleted)`，删除写 deleted=id |

### M4 实测追加（2026-10-14 全部亲历，均已在代码注释中标记）

| 坑 | 症状 | 解法 |
|---|---|---|
| seata-server 2.0 镜像优先读 application.yml | 挂载 registry.conf 无效，TC 不注册 Nacos | 覆盖 **application.yml**（默认 registry.type=file）；SEATA_IP 环境变量在该镜像为装饰性（实测无效） |
| seata-server 注册容器内网 IP | 客户端 `no available service found in cluster 'default'`，全局事务全失败 | 容器内探测 172.x IP 宿主不可达：Nacos 注册侧无 ip 覆盖字段 → 客户端改 **registry.type=file + service.grouplist.default=127.0.0.1:8091**（宿主端口映射可达） |
| seata file 直连的 grouplist 键名 | `service.default.grouplist or service.grouplist.default configuration item is required` | 必须用点分键 **`service.grouplist.default`**（`default-grouplist` kebab 不生效） |
| RocketMQ 容器 `sh mqbroker` 崩溃 | ExitCode 253 循环重启、日志停在 logback | 脚本是 bash（含 `${var:0:1}` 等特性），`sh` 执行报 Bad substitution → 用官方 entrypoint 关键词 `command: broker/nameserver` |
| RocketMQ 容器内存默认 2g | JVM 启动失败/被 kill | 官方支持 **HEAP_OPTS 环境变量**覆盖（JAVA_OPT_EXT 仅追加不可靠） |
| RocketMQ store 卷权限 | 非 root 用户（uid 3000）无法写卷 | **store 挂载宿主目录并 chmod 777**（教学级；生产用 fsGroup/initContainer） |
| broker namesrvAddr 写 127.0.0.1 | broker 注册不到 namesrv（容器内各自为政） | 容器网络内用**服务名** `rmq-namesrv:9876`；brokerIP1 保持宿主可达 |
| 事务消息消费无声跳过 | 消费者无日志、offset 照常推进、消息不触发 listener | **TAG 必须用 destination `topic:tag` 语法**（`ORDER_TOPIC:ORDER_CREATED`）；spring header 的 TAGS 在 sendMessageInTransaction 路径不转换 |
| 事务消息投递延迟（观察修正） | 曾观测到 ~60s 才消费 | 经排查属误判：与「商品库存耗尽 → 下单回滚 → 无消息」混为一谈；链路正常时投递 0.1~3s（实测 0.08s） |
| Sentinel 服务侧限流与并发压测互扰 | 并发 20 全被 429/防重键拦截 | 压测须**不同用户**（防重键 per-user 语义）且限流阈值留足吞吐（QPS 60） |
| @ConditionalOnMissingBean 自我匹配 | 条件 bean 永不注册（组件类上） | 类级条件评估时已含自身定义 → 用 **@Bean 方法级条件**（NoopPermissionConfig） |
| micrometer-tracing 需 actuator | Zipkin 永远空 trace | tracing 自动配置位于 spring-boot-actuator-autoconfigure → **必须引入 spring-boot-starter-actuator** |

### M3 实测追加（2026-10-14 全部亲历）

| 坑 | 症状 | 解法 |
|---|---|---|
| OpenFeign / Gateway 的 lb:// 缺负载均衡 | Feign 报 `No Feign Client for loadBalancing defined`；网关静默启用 NoLoadBalancerClientFilter 一律 503 | Spring Cloud 新版不再传递依赖：**显式引入 `spring-cloud-starter-loadbalancer`**（网关与 Feign 调用方都要） |
| gateway 引入 servlet security | `conversionServicePostProcessor` bean 冲突启动失败 | ms-common-security 的两 starter 改 **optional**，Servlet/Reactive 服务各自显式引入 spring-boot-starter-security |
| 网关端口被占 | gateway 绑定失败 APPLICATION FAILED | 8080 被 java-pro-gateway 占用 → 错开 **8089**（与 3307/6380 同类协作） |
| Feign fallbackFactory 类字面量 | 接口模块编译期找不到 fallback 类 | fallback 类必须与 @FeignClient 接口**同模块**（ms-api） |
| Feign fallback 未注入 | `No fallbackFactory instance ... found` | fallbackFactory 类需要 **@Component**（Feign+Sentinel 按 bean 查找） |
| 网关调试「全绿但 503」时间成本 | 无日志定位难 | 先开 `logging.level.org.springframework.cloud.loadbalancer=debug` 看 filter 链——NoLoadBalancerClientFilter 一现身即破案 |

### M2 实测追加（2026-10-14 全部亲历，均已在代码注释中标记）

| 坑 | 症状 | 解法 |
|---|---|---|
| easy-captcha 算术验证码 | 生成验证码 NPE（Nashorn 引擎为 null） | JDK 15+ 移除 Nashorn，`ArithmeticCaptcha` 依赖 JS 引擎 → 换 `SpecCaptcha`（纯字符） |
| Knife4j 4.5.0 × springdoc 2.9.x | 首次请求 `NoSuchMethodError: getGroupConfigs()` | springdoc 2.9 中该方法返回类型 List→Set，与 Knife4j 编译期不兼容 → 弃 Knife4j 用裸 springdoc |
| hutool `toBean(jsonArray, HashSet.class)` | 权限缓存读取解析异常（"must begin with '{'"），被过滤器吞成 401 | JSON 数组无法直接 toBean 成集合，必须 `TypeReference<HashSet<String>>` 泛型反序列化 |
| `@Valid` 先于方法体执行 | 路径参数注入 DTO 字段标 `@NotNull` 恒 400（注入发生在校验后） | DTO 不标该校验，userId 由 Controller 注入，Service 层兜底判空 |
| `@PreAuthorize` 拒绝被兜底 | 无权限返回 500「系统繁忙」而非 403 | AccessDeniedException 抛于方法拦截器内，被 Advice 的 Exception 兜底捕获；须显式 handler 转 403 |
| spring-boot-starter-security 默认安全 | 引入依赖即全端点 401（无自定义链时） | SecurityFilterChain 必须显式配置白名单（M1 期 permitAll、M2 起正式链） |
| 长 base64 密钥手抄进配置 | 粘贴丢字符 → base64 解码失败 | 升级为 JwtKeyStore：首启自动生成 RSA 密钥对落盘 `~/.javaadmin/jwt/`，重启复用 |

| 坑 | 症状 | 解法 |
|---|---|---|
| MP 3.5.9+ 分页插件类不存在 | `PaginationInnerInterceptor cannot find symbol` / 分页静默失效 | 补依赖 `mybatis-plus-jsqlparser`（插件被拆到独立模块） |
| 未继承 starter-parent 时 spring-boot repackage 不执行 | 产物 jar 仅几十 KB、无法 java -jar | 显式声明 plugin `<execution><goal>repackage</goal></execution>` |
| Jackson 注册 ToStringSerializer 报错 | `Unknown handled type in ToStringSerializer` | 无类型序列化器只能走 `SimpleModule.addSerializer()`，`builder.serializers()` 需带泛型类型 |
| 增量构建资源残留 | Flyway `Found more than one migration with version 2` | 删资源文件后必须 `mvn clean`（target/classes 不会自动清理） |
| Flyway 11 失败迁移锁死 | `Detected failed migration ... run repair` | 不再自动重跑：先清 DB 半成品，再 `DELETE FROM flyway_schema_history WHERE success=0`，修正脚本后重启 |

## 关键设计决策

1. **版本线取保守稳定**（Boot 3.5.16 + SC 2025.0.3 + SCA 2025.0.0.0）：官方兼容表整行；教程/排障检索命中率最高；不追 Boot 4。
2. **Seata 锁 2.0.0**：Central+镜像+官网三方一致的最高可用制品；client/server 同 minor 是硬约束。
3. **MyBatis-Plus > JPA**：国内企业主流、显式 SQL 可控可调优、面试命中率高；教学要点是单条原子扣减 SQL。
4. **JWT 双 token + Redis 会话 > 纯无状态/纯 Session**：可登出、可踢人、refresh 旋转、改权限实时生效；Redis 一个中间件承载缓存/会话/锁/限流。
5. **网关验签一次、服务内统一重建 SecurityContext**（不引入每服务 oauth2ResourceServer）：教学最简信任模型；隔离保障=业务服务不映射宿主端口。
6. **同链路双事务范式**：Seata 保订单+库存原子，MQ 事务消息保"落单与加积分"最终一致——本项目教学价值核心。
7. **防超卖以 DB 原子 UPDATE 为主防线**，Redisson 仅教学演示载体。
8. **前端同仓库 + 两段式接入（M2.5）**：中途只能 curl 验证会打击零基础学习者；M1 就前后端并行则报错分不清层。
9. **不默认引 xxl-job**：@Scheduled+Redisson 锁覆盖当前场景，留 M6 可选。

## 待确认项（动工前复核，版本以官方当期「版本说明」为准，不一致整体平移至更保守行）

1. SCA 2025.0.0.0 内置 nacos-client 3.1.1 与 server 2.5.4 的兼容性（不兼容则 server 升 3.2.4）
2. Seata 是否已有高于 2.0.0 的可分发制品，及 2.0.0 与 Boot 3.5 自动配置兼容风险（预案：手工注册 Seata Bean 替代 starter 自动配置）
3. Redisson 4.8.0 的 JDK 基线（当前取 3.52.0 保守线）
4. **MinIO 镜像源阻塞**（2026-10-12 实测）：quay.io 网络不可达（401）；docker.io/minio/minio 官方已停更（仓库不存在）；registry.min.io 不可达。已从 M0 compose 移除，M6 前恢复（恢复顺序：quay.io → registry.min.io → 国内镜像站），当前 pin tag RELEASE.2025-10-15T17-29-55Z 待确认
5. 已关闭（2026-10-14）：Knife4j 4.5.0 配 springdoc 2.9.1 实测 NoSuchMethodError（`SpringDocConfigProperties.getGroupConfigs()` 返回类型 List→Set），**已弃 Knife4j 改裸 springdoc 2.9.1**（备选方案执行）
6. RocketMQ 5.5.0 镜像 + starter 2.3.6 端到端验证
7. Sentinel dashboard 独立 jar 与 SCA 内置 sentinel-core 版本一致
8. Boot 3.5 线 OSS 支持截止日期
9. 全部 `?` 版本号（Nacos/Seata/RocketMQ/Zipkin 镜像 tag）以官方 wiki「版本说明」当期为准
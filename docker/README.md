# docker/ — 容器化资源目录

| 路径 | 用途 | 启用里程碑 |
|---|---|---|
| `mysql/init/00-create-databases.sql` | MySQL 首次初始化建库（四业务库） | M0 |
| `nacos/config/*.yaml` + `init-config.sh` | Nacos 配置中心 dataId 定义与幂等灌入（common.yaml + 每服务 yaml） | M3 |
| `rocketmq/broker.conf` | RocketMQ broker 配置（含 `brokerIP1=宿主可达 IP` 关键项） | M4 |

- 编排文件：根目录 `docker-compose.yml`（基础设施）与 `docker-compose.app.yml`（业务服务，M5）
- 一键启动：根目录 `./up.sh`
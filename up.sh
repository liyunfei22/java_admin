#!/usr/bin/env bash
# ============================================================
# java-admin 基础设施一键启动（M0）
#   拉镜像 → 启动 MySQL/Redis/Nacos/Zipkin/MinIO → 等待健康 → 提示访问信息
# 后续里程碑扩展：
#   M4: init-config.sh（幂等灌 Nacos 配置）+ seata/rocketmq 拉起
#   M5: 业务服务与前端（docker-compose.app.yml）接入
# ============================================================
set -euo pipefail
cd "$(dirname "$0")"

# MinIO 因镜像源不可达暂缓（见 docker-compose.yml 注释），M6 前恢复
SERVICES=(mysql redis nacos zipkin)

echo "==> 拉取并启动基础设施: ${SERVICES[*]}"
docker compose up -d "${SERVICES[@]}"

echo "==> 等待全部容器 healthy..."
for i in $(seq 1 60); do
  all_healthy=true
  for svc in "${SERVICES[@]}"; do
    status=$(docker inspect --format '{{.State.Health.Status}}' "java-admin-$svc" 2>/dev/null || echo "missing")
    if [ "$status" != "healthy" ]; then
      all_healthy=false
      echo "    [$svc] $status"
    fi
  done
  if [ "$all_healthy" = true ]; then
    echo "==> 全部基础设施就绪 ✓"
    break
  fi
  if [ "$i" -eq 60 ]; then
    echo "==> 等待超时，请执行 docker compose ps 排查（可能是首次拉镜像较慢）" >&2
    exit 1
  fi
  sleep 5
done

cat <<'EOF'
------------------------------------------------------------
 Java-admin 基础设施已就绪
------------------------------------------------------------
  Nacos 控制台  http://localhost:8848/nacos   （nacos / nacos）
  Zipkin        http://localhost:9411
  MySQL         localhost:3307  root / root123456   （3306 被 java-pro 占用，已错开）
  Redis         localhost:6380                      （6379 被 java-pro 占用，已错开）
------------------------------------------------------------
 停止全部：  docker compose down
 清空数据：  docker compose down -v   （连数据卷一起删）
------------------------------------------------------------
EOF
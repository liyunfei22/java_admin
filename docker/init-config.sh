#!/usr/bin/env bash
# ============================================================
# 幂等灌入 Nacos 配置中心（M3）
#   把 docker/nacos/config/*.yaml 发布到 Nacos（DEFAULT_GROUP），重复执行即覆盖
# 用法：./docker/init-config.sh
# ============================================================
set -euo pipefail
cd "$(dirname "$0")/.."

NACOS_URL="http://localhost:8848/nacos/v1/cs/configs"
CONFIG_DIR="docker/nacos/config"
FILES=("common.yaml" "ms-system.yaml" "ms-auth.yaml" "ms-order.yaml" "ms-product.yaml" "ms-points.yaml")

for f in "${FILES[@]}"; do
  code=$(curl -s -o /dev/null -w "%{http_code}" -X POST "$NACOS_URL" \
    --data-urlencode "dataId=$f" \
    --data-urlencode "group=DEFAULT_GROUP" \
    --data-urlencode "type=yaml" \
    --data-urlencode "content=$(cat "$CONFIG_DIR/$f")")
  echo "[$code] 发布 $f"
done

echo "== 已发布配置列表 =="
for f in "${FILES[@]}"; do
  value=$(curl -s "$NACOS_URL?dataId=$f&group=DEFAULT_GROUP")
  echo "--- $f ---"
  echo "$value" | grep -E "note|node|host|port" | head -4 || true
done
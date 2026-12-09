#!/usr/bin/env bash
# 在生产服务器上执行一段 SQL（从标准输入读取），用于快速排查生产数据。
# 用法：ssh ecommerce 'bash /www/java/erp-boot/query-prod.sh' < query.sql
set -euo pipefail

cd /www/java/erp-boot
set -a
. ./.env
set +a

TMP="$(mktemp /tmp/erp_query_XXXXXX.sql)"
trap 'rm -f "$TMP"' EXIT
cat > "$TMP"

mysql --protocol=TCP -h127.0.0.1 -u"$DB_USERNAME" -p"$DB_PASSWORD" \
      --default-character-set=utf8mb4 erp_db < "$TMP"

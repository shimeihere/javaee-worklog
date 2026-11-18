#!/usr/bin/env bash
# ============================================================
#  Worklog 演示数据一键重灌（macOS / Linux / Git Bash）
#  DROP 库 -> 建 8 张表 -> 灌演示数据。
#  演示数据里的日期都是 CURDATE() 相对生成的，任何一天跑都像"最近几天"。
#  用法： ./db-reset.sh        或        DB_PASS=xxx ./db-reset.sh
# ============================================================
set -euo pipefail

cd "$(dirname "$0")"

DB_USER="${DB_USER:-root}"
DB_PASS="${DB_PASS:-123456}"
SQL_FILE="sql/init.sql"

if ! command -v mysql >/dev/null 2>&1; then
  echo "[ERROR] mysql client not found in PATH." >&2
  exit 1
fi

if [ ! -f "$SQL_FILE" ]; then
  echo "[ERROR] $SQL_FILE not found." >&2
  exit 1
fi

echo "[WARN] Database 'worklog' will be DROPPED and rebuilt with demo data."
echo "       Anything you typed by hand in the browser will be gone."
read -r -p "Continue? [y/N] " answer
case "$answer" in
  [yY]|[yY][eE][sS]) ;;
  *) echo "[INFO] cancelled, nothing changed."; exit 0 ;;
esac

mysql -u"$DB_USER" -p"$DB_PASS" --default-character-set=utf8mb4 < "$SQL_FILE"

echo
echo "[OK] worklog rebuilt. Demo reports are dated relative to TODAY."
echo "     admin / boss / liyue / wangfan   password 123456"
echo "     Restart Tomcat if it was running (Druid pool holds old connections)."

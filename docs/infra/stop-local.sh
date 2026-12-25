#!/usr/bin/env bash
# 停止本地启动的后端服务（名单与 run-local.sh 一致；不停止 Docker 中的 nacos/mysql/redis）
set -u
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
PID_DIR="$ROOT/logs/pid"

for name in fci-gateway fci-oms fci-art fci-omp fci-pur fci-store fci-stk fci-fin fci-crm fci-auth fci-employee; do
	pid_file="$PID_DIR/$name.pid"
	if [ ! -f "$pid_file" ]; then
		echo "[skip] $name 无 PID 记录"
		continue
	fi
	pid="$(cat "$pid_file")"
	powershell -NoProfile -Command "Stop-Process -Id $pid -Force -ErrorAction SilentlyContinue" >/dev/null 2>&1
	echo "[stop] $name pid=$pid"
	rm -f "$pid_file"
done
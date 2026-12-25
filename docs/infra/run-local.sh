#!/usr/bin/env bash
# 本地开发启动：后端服务以独立进程（java -jar）运行，复用宿主机 Docker 中的 nacos/mysql/redis。
# 全部业务服务统一连接单库 fci_retail（建库脚本：infra/sql/fci_retail_schema.sql）。
# 用法：bash infra/run-local.sh   （先 mvn -DskipTests package）
#       bash infra/stop-local.sh
set -u

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
ROOT_WIN="$(cygpath -w "$ROOT" 2>/dev/null || echo "$ROOT")"
JAVA_BIN="${JAVA_BIN:-E:/IntelliJ IDEA 2025.1.4.1/jbr/bin/java.exe}"
JAVA_WIN="$(cygpath -w "$JAVA_BIN" 2>/dev/null || echo "$JAVA_BIN")"

export NACOS_ADDR="${NACOS_ADDR:-127.0.0.1:8848}"
export NACOS_NAMESPACE="${NACOS_NAMESPACE:-fci-dev}"
export MYSQL_ADDR="${MYSQL_ADDR:-127.0.0.1:3306}"
export MYSQL_USER="${MYSQL_USER:-root}"
export MYSQL_PASSWORD="${MYSQL_PASSWORD:-123456}"
export MYSQL_DB="${MYSQL_DB:-fci_retail}"
export REDIS_ADDR="${REDIS_ADDR:-127.0.0.1}"
# 共享 redis-shared 容器启动参数为 --requirepass 123456
export REDIS_PASSWORD="${REDIS_PASSWORD:-123456}"
export EMPLOYEE_URL="${EMPLOYEE_URL:-http://127.0.0.1:9100}"
export FCI_KEY_DIR="${FCI_KEY_DIR:-$ROOT/keys}"

LOG_DIR="$ROOT/logs"
PID_DIR="$LOG_DIR/pid"
mkdir -p "$LOG_DIR" "$PID_DIR" "$FCI_KEY_DIR"

start_one() {
	local name="$1" jar="$2" port="$3"
	local pid_file="$PID_DIR/$name.pid"
	if [ -f "$pid_file" ] && powershell -NoProfile -Command "Get-Process -Id $(cat "$pid_file") -ErrorAction SilentlyContinue" >/dev/null 2>&1; then
		echo "[skip] $name 已在运行（pid $(cat "$pid_file")）"
		return 0
	fi
	if [ ! -f "$ROOT/$jar" ]; then
		echo "[error] 缺少 $jar，请先执行：mvn -DskipTests package" >&2
		return 1
	fi
	local out_win err_win jar_win
	out_win="$(cygpath -w "$LOG_DIR/$name.out.log")"
	err_win="$(cygpath -w "$LOG_DIR/$name.err.log")"
	jar_win="$(cygpath -w "$ROOT/$jar")"
	# Start-Process 让进程脱离当前 shell，关闭终端也不退出
	local pid
	pid=$(powershell -NoProfile -Command "\$p = Start-Process -FilePath '$JAVA_WIN' -ArgumentList '-jar','$jar_win' -WorkingDirectory '$ROOT_WIN' -RedirectStandardOutput '$out_win' -RedirectStandardError '$err_win' -WindowStyle Hidden -PassThru; \$p.Id")
	pid=${pid//[[:space:]]/}
	echo "$pid" >"$pid_file"
	echo "[start] $name pid=$pid port=$port log=$LOG_DIR/$name.out.log"
}

wait_port() {
	local port="$1" i
	for i in $(seq 1 90); do
		if (echo >/dev/tcp/127.0.0.1/"$port") >/dev/null 2>&1; then
			return 0
		fi
		sleep 2
	done
	echo "[error] 端口 $port 未在 180s 内就绪" >&2
	return 1
}

start_one fci-employee fci-employee/target/fci-employee.jar 9100 && wait_port 9100 || exit 1
start_one fci-auth fci-auth/target/fci-auth.jar 9000 && wait_port 9000 || exit 1
start_one fci-crm fci-crm/target/fci-crm.jar 9101 && wait_port 9101 || exit 1
start_one fci-fin fci-fin/target/fci-fin.jar 9102 && wait_port 9102 || exit 1
start_one fci-stk fci-stk/target/fci-stk.jar 9200 && wait_port 9200 || exit 1
start_one fci-store fci-store/target/fci-store.jar 9300 && wait_port 9300 || exit 1
start_one fci-pur fci-pur/target/fci-pur.jar 9301 && wait_port 9301 || exit 1
start_one fci-omp fci-omp/target/fci-omp.jar 9400 && wait_port 9400 || exit 1
start_one fci-art fci-art/target/fci-art.jar 9500 && wait_port 9500 || exit 1
start_one fci-oms fci-oms/target/fci-oms.jar 9600 && wait_port 9600 || exit 1
start_one fci-gateway fci-gateway/target/fci-gateway.jar 9999 && wait_port 9999 || exit 1

echo
echo "全部就绪（数据库 ${MYSQL_DB}）："
echo "  gateway  http://127.0.0.1:9999"
echo "  auth     http://127.0.0.1:9000"
echo "  employee http://127.0.0.1:9100"
echo "  crm      http://127.0.0.1:9101"
echo "  fin      http://127.0.0.1:9102"
echo "  stk      http://127.0.0.1:9200"
echo "  store    http://127.0.0.1:9300"
echo "  pur      http://127.0.0.1:9301"
echo "  omp      http://127.0.0.1:9400"
echo "  art      http://127.0.0.1:9500"
echo "  oms      http://127.0.0.1:9600"
echo "  nacos    http://127.0.0.1:8848/nacos （命名空间 ${NACOS_NAMESPACE}）"
echo
echo "登录：curl -X POST http://127.0.0.1:9999/auth/login -H \"Content-Type: application/json\" -d '{\"username\":\"1001\",\"password\":\"123456\"}'"
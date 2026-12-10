#!/usr/bin/env bash
# 接口基准测试：对三个主要查询各发 N 次请求，输出 avg / p50 / p95 / max
# 用法: bash tools/perf-bench.sh [BASE_URL] [N]
BASE=${1:-http://127.0.0.1:8080}
N=${2:-30}
TOKEN=$(curl -s -m 5 -X POST "$BASE/api/auth/login" -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin2026"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')
if [ -z "$TOKEN" ]; then echo "登录失败"; exit 1; fi

bench() {
  local name=$1 url=$2
  for i in $(seq 1 5); do curl -s -o /dev/null -m 10 "$url" -H "X-Token: $TOKEN"; done
  local times=() t
  for i in $(seq 1 "$N"); do
    t=$(curl -s -o /dev/null -w "%{time_total}" -m 10 "$url" -H "X-Token: $TOKEN")
    times+=("$t")
  done
  printf '%-24s' "$name"
  printf '%s\n' "${times[@]}" | sort -n | awk -v n="$N" \
    '{a[NR]=$1; s+=$1} END {printf "avg=%6.1fms  p50=%6.1fms  p95=%6.1fms  max=%6.1fms\n", s/NR*1000, a[int(NR*0.5)]*1000, a[int(NR*0.95)]*1000, a[NR]*1000}'
}

TODAY=$(date +%Y-%m-%d)
END=$(date -d "+60 days" +%Y-%m-%d)
echo "== 基准测试  N=$N  $(date '+%H:%M:%S') =="
bench "members 20/page"  "$BASE/api/members?pageNum=1&pageSize=20"
bench "reservations 20/pg" "$BASE/api/reservations?pageNum=1&pageSize=20"
bench "schedules 60d"    "$BASE/api/schedules?startDate=$TODAY&endDate=$END"

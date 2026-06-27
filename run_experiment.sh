#!/usr/bin/env bash
set -euo pipefail
CSV=${1:-./user_behavior.csv}
CURRENT_USER=$(id -un)
if [ "$CURRENT_USER" = "root" ]; then
  echo "请退出 root，并使用普通 Linux 用户运行本实验：exit"
  exit 2
fi
HDFS_BASE=/user/${CURRENT_USER}/user_behavior
HDFS_IN=${HDFS_BASE}/input
HDFS_OUT=${HDFS_BASE}/output
test -f "$CSV" || { echo "找不到CSV: $CSV"; exit 1; }
command -v java >/dev/null || { echo "未找到 java，请检查当前用户的环境变量"; exit 1; }
command -v hadoop >/dev/null || { echo "未找到 hadoop，请先执行 source ~/.bashrc"; exit 1; }
command -v hdfs >/dev/null || { echo "未找到 hdfs，请先执行 source ~/.bashrc"; exit 1; }
command -v mapred >/dev/null || { echo "未找到 mapred，请检查 Hadoop MapReduce 环境"; exit 1; }
command -v mvn >/dev/null || { echo "未找到 mvn，请检查 Maven 环境变量"; exit 1; }
command -v jps >/dev/null && jps || echo "提示：未找到 jps，跳过进程列表"
test -n "${HADOOP_HOME:-}" || { echo "HADOOP_HOME 未设置，请执行 source ~/.bashrc"; exit 1; }
export HADOOP_MAPRED_HOME="${HADOOP_MAPRED_HOME:-$HADOOP_HOME}"
MAPRED_CP="$(mapred classpath)"
hdfs dfs -mkdir -p "$HDFS_IN"
hdfs dfs -put -f "$CSV" "$HDFS_IN/user_behavior.csv"
hdfs dfs -ls "$HDFS_IN"
mvn clean test package
hdfs dfs -rm -r -f "$HDFS_OUT" || true
hadoop jar target/user-behavior-analysis-1.0.0.jar \
  -D mapreduce.framework.name=yarn \
  -D "mapreduce.application.classpath=$MAPRED_CP" \
  -D mapreduce.map.java.opts=-Xmx512m \
  -D mapreduce.reduce.java.opts=-Xmx512m \
  all "$HDFS_IN/user_behavior.csv" "$HDFS_OUT"
for d in quality funnel dimension engagement; do echo "===== $d ====="; hdfs dfs -cat "$HDFS_OUT/$d/part-r-*"; done
rm -rf results && mkdir results
hdfs dfs -get "$HDFS_OUT"/* results/
python3 tools/verify_results.py "$CSV" results/funnel
if python3 -c 'import matplotlib' >/dev/null 2>&1; then
  python3 tools/generate_charts.py "$CSV" charts
  python3 tools/visualize_results.py
  python3 tools/visualize_dimension.py
else
  echo "未安装 matplotlib，保留实验包中已生成的 charts；如需重画请执行: python3 -m pip install matplotlib"
fi
echo "全部完成：结果在 results，图表在 charts"

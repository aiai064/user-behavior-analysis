# 基于 Hadoop MapReduce 的电商用户行为分析

本项目是《大数据开发基础》课程期末作品。项目以电商访问行为数据为研究对象，使用 HDFS 存储原始 CSV，通过 YARN 提交 Java MapReduce 作业，完成数据质量检查、五级访问漏斗、多维用户分群、年龄与访问深度分析，并使用 Python 对 Hadoop 输出进行独立核验和可视化。

> 实验使用普通 Linux 用户运行。下文以用户 `hadoop` 为例，项目目录为 `/home/hadoop/user-behavior-analysis`，HDFS 根目录为 `/user/hadoop/user_behavior`。如使用其他用户名，请同步替换路径；不要切换到 `root` 运行。

## 1. 项目目标

项目围绕以下问题展开：

- 原始数据是否完整，UNKNOWN 和异常年龄分别有多少？
- 用户从主页到确认页的五级访问漏斗如何变化？
- 漏斗中损失最明显的环节在哪里？
- 新老用户、性别、市场、设备、操作系统和来源渠道的转化率有何差异？
- 年龄段和访问页面深度与确认转化率有什么关系？
- Hadoop 输出能否通过 Python 离线计算得到完全一致的结果？

## 2. 数据集来源与使用说明

本项目使用的数据集由项目作者从 **和鲸社区（Heywhale）** 获取：

- 数据集页面：<https://www.heywhale.com/mw/dataset/66741e3249250a6d22014647>
- 本地数据文件：`user_behavior.csv`（公开仓库不直接附带，请从数据集页面下载后放到项目根目录）
- 获取日期：2026-06-24
- 使用目的：课程学习、Hadoop MapReduce 实验与非商业分析

本仓库不声明对原始数据集拥有所有权。数据集的作者信息、许可范围、转载要求及最新说明应以和鲸社区原页面为准。为避免二次分发授权不明确，公开仓库仅保留数据下载链接、字段说明、分析代码和图表结果，不提交原始 CSV。

### 2.1 数据规模

- 数据记录：100,000 条（另有 1 行表头）
- 字段数量：13 个
- 文件编码：UTF-8 CSV
- 文件大小：约 4.4 MB
- 漏斗阶段：主页、列表页、商品页、支付页、确认页

### 2.2 字段说明

| 字段 | 类型 | 说明 |
|---|---:|---|
| `new_user` | int | 新老用户标记；`1` 表示新用户，`0` 表示回访用户 |
| `age` | int | 用户年龄；大于 100 的记录归为异常年龄 |
| `sex` | string | 用户性别，可能出现 `UNKNOWN` |
| `market` | string | 市场或区域编号 |
| `device` | string | 访问设备，如 `desktop`、`mobile` |
| `operative_system` | string | 操作系统，如 Android、iOS、Windows、macOS |
| `source` | string | 流量来源，如 Direct、Seo、Ads |
| `total_pages_visited` | int | 本次访问浏览的总页面数 |
| `home_page` | int | 是否访问主页，取值为 0/1 |
| `listing_page` | int | 是否访问列表页，取值为 0/1 |
| `product_page` | int | 是否访问商品页，取值为 0/1 |
| `payment_page` | int | 是否访问支付页，取值为 0/1 |
| `confirmation_page` | int | 是否到达确认页；本项目将其作为最终转化标记 |

数据示例：

```csv
new_user,age,sex,market,device,operative_system,source,total_pages_visited,home_page,listing_page,product_page,payment_page,confirmation_page
0,17,Female,1,mobile,android,Direct,3,1,1,1,0,0
0,27,Male,2,mobile,iOS,Direct,5,1,0,0,0,0
0,24,Female,1,mobile,android,Seo,4,1,1,0,0,0
```

### 2.3 已知数据质量情况

| 检查项 | 数量 |
|---|---:|
| 合法记录 | 100,000 |
| 无效记录 | 0 |
| `sex=UNKNOWN` | 773 |
| `device=UNKNOWN` | 133 |
| `operative_system=UNKNOWN` | 217 |
| `source=UNKNOWN` | 123 |
| 异常年龄（`age > 100`） | 2 |

UNKNOWN 记录保留在数据质量统计和分组分析中；异常年龄在年龄分桶时单独归入 `ABNORMAL`，不会混入正常年龄段。

## 3. 技术栈

| 组件 | 推荐版本 | 用途 |
|---|---|---|
| Java | JDK 8 | 编写和运行 MapReduce |
| Hadoop | 3.3.4 | HDFS、YARN、MapReduce |
| Maven | 3.x | 依赖管理、测试和 JAR 打包 |
| JUnit | 4.13.2 | 记录解析和分桶边界测试 |
| Python | 3.x | 离线核验与图表生成 |
| matplotlib | 3.x | 生成漏斗、分群和访问深度图表 |

## 4. 项目结构

```text
user-behavior-analysis/
├── README.md
├── pom.xml
├── run_experiment.sh
├── user_behavior.csv        # 本地下载后放置，Git 不跟踪
├── src/
│   ├── main/java/com/bigdata/userbehavior/
│   │   ├── UserBehaviorDriver.java
│   │   ├── model/
│   │   │   └── UserBehaviorRecord.java
│   │   └── job/
│   │       ├── DataQualityJob.java
│   │       ├── FunnelAnalysisJob.java
│   │       ├── DimensionConversionJob.java
│   │       └── EngagementConversionJob.java
│   └── test/java/com/bigdata/userbehavior/model/
│       └── UserBehaviorRecordTest.java
├── tools/
│   ├── verify_results.py
│   ├── generate_charts.py
│   ├── visualize_results.py
│   └── visualize_dimension.py
├── charts/
│   ├── funnel.png
│   ├── dimension_conversion.png
│   ├── source_conversion.png
│   ├── device_conversion.png
│   ├── age_conversion.png
│   └── engagement_conversion.png
└── target/
    └── user-behavior-analysis-1.0.0.jar
```

## 5. 核心模块

### 5.1 `UserBehaviorRecord`

统一解析 13 个 CSV 字段，完成空字符串和 `0` 到 `UNKNOWN` 的规范化，并提供年龄分桶、访问深度分桶和新老用户标签。

### 5.2 `DataQualityJob`

通过 Hadoop Counter 统计：

- `TOTAL`、`VALID`、`INVALID`
- `UNKNOWN_SEX`、`UNKNOWN_DEVICE`、`UNKNOWN_OS`、`UNKNOWN_SOURCE`
- `ABNORMAL_AGE`

### 5.3 `FunnelAnalysisJob`

统计 `home_page → listing_page → product_page → payment_page → confirmation_page` 五级人数。Mapper 发出阶段编号，Combiner 和 Reducer 汇总人数，并使用单 Reducer 保证阶段顺序稳定。

### 5.4 `DimensionConversionJob`

一次扫描同时计算以下维度的访问人数、确认人数、平均访问页面数和确认转化率：

- 新老用户 `user_type`
- 性别 `sex`
- 市场 `market`
- 设备 `device`
- 操作系统 `os`
- 来源渠道 `source`

### 5.5 `EngagementConversionJob`

年龄分桶：`17-20`、`21-25`、`26-30`、`31-40`、`41-50`、`51+`、`ABNORMAL`。

访问深度分桶：`1-3`、`4-6`、`7-10`、`11-15`、`16+`。

### 5.6 `UserBehaviorDriver`

统一接收运行模式、输入路径和输出根目录：

```text
quality | funnel | dimension | engagement | all
```

推荐使用 `all` 模式；它会在输出根目录下建立四个子目录。

## 6. Hadoop/YARN 前置配置

本项目适用于单节点教学虚拟机。下文以普通用户 `hadoop` 为例，开始前执行：

```bash
whoami
source ~/.bashrc
java -version
hadoop version
mvn -version
yarn node -list
```

`whoami` 应输出当前普通用户名，不应输出 `root`。

### 6.1 `mapred-site.xml`

确保 MapReduce 使用 YARN：

```xml
<property>
  <name>mapreduce.framework.name</name>
  <value>yarn</value>
</property>
```

### 6.2 `yarn-site.xml`

NodeManager 必须启用 MapReduce Shuffle：

```xml
<property>
  <name>yarn.nodemanager.aux-services</name>
  <value>mapreduce_shuffle</value>
</property>
<property>
  <name>yarn.nodemanager.aux-services.mapreduce_shuffle.class</name>
  <value>org.apache.hadoop.mapred.ShuffleHandler</value>
</property>
```

教学虚拟机可能因 JVM 虚拟内存大于 YARN 默认比例而杀死容器。单节点实验环境可加入：

```xml
<property>
  <name>yarn.nodemanager.vmem-check-enabled</name>
  <value>false</value>
</property>
```

> 该配置用于资源有限的单节点教学环境。生产环境应合理设置容器内存、JVM 参数和 `yarn.nodemanager.vmem-pmem-ratio`，不建议简单关闭检查。

修改配置后重启 YARN：

```bash
stop-yarn.sh
start-yarn.sh
sleep 5
yarn node -list
```

## 7. 构建与测试

```bash
cd /home/hadoop/user-behavior-analysis
mvn clean test package
```

成功标志：

```text
Tests run: 4, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

生成文件：

```text
target/user-behavior-analysis-1.0.0.jar
```

## 8. 一键运行

安装可视化依赖（首次运行）：

```bash
python3 -m pip install --user matplotlib
```

执行：

```bash
cd /home/hadoop/user-behavior-analysis
sed -i 's/\r$//' run_experiment.sh
chmod +x run_experiment.sh
source ~/.bashrc
./run_experiment.sh
```

脚本会依次完成：

1. 检查当前用户和 Java/Hadoop/HDFS/Maven 命令；
2. 上传 `user_behavior.csv` 到 HDFS；
3. 执行 JUnit 测试并打包 JAR；
4. 清理本项目旧输出；
5. 以 YARN 模式运行四个 MapReduce 作业；
6. 输出四类 HDFS 结果；
7. 下载结果到本地 `results/`；
8. 运行 Python 独立核验；
9. 生成分析图表。

## 9. 手动运行

### 9.1 上传数据

```bash
hdfs dfs -mkdir -p /user/hadoop/user_behavior/input
hdfs dfs -put -f user_behavior.csv /user/hadoop/user_behavior/input/user_behavior.csv
hdfs dfs -ls /user/hadoop/user_behavior/input
```

### 9.2 提交全部作业

```bash
export HADOOP_MAPRED_HOME="$HADOOP_HOME"
MAPRED_CP="$(mapred classpath)"

hdfs dfs -rm -r -f /user/hadoop/user_behavior/output

hadoop jar target/user-behavior-analysis-1.0.0.jar \
  -D mapreduce.framework.name=yarn \
  -D "mapreduce.application.classpath=$MAPRED_CP" \
  -D mapreduce.map.java.opts=-Xmx512m \
  -D mapreduce.reduce.java.opts=-Xmx512m \
  all \
  /user/hadoop/user_behavior/input/user_behavior.csv \
  /user/hadoop/user_behavior/output
```

### 9.3 查看结果

```bash
for name in quality funnel dimension engagement; do
  echo "===== $name ====="
  hdfs dfs -cat "/user/hadoop/user_behavior/output/$name/part-r-*"
done
```

YARN 页面：`http://<VM_IP>:8088/cluster/apps/SUCCEEDED`

HDFS 页面：`http://<VM_IP>:9870/explorer.html#/user/hadoop/user_behavior/output`

## 10. Python 核验与可视化

导出 Hadoop 结果：

```bash
rm -rf results
mkdir results
hdfs dfs -get /user/hadoop/user_behavior/output/* results/
```

核验漏斗：

```bash
python3 tools/verify_results.py user_behavior.csv results/funnel
```

成功时最后一行输出：

```text
PASS
```

生成全部基础图表：

```bash
python3 tools/generate_charts.py user_behavior.csv charts
```

生成报告专用中文版图表：

```bash
python3 tools/visualize_results.py
python3 tools/visualize_dimension.py
```

图表示例：

![五级访问漏斗](charts/funnel.png)

![渠道与设备转化率](charts/dimension_conversion.png)

## 11. 正确结果基准

### 11.1 五级漏斗

| 阶段 | 人数 | 相邻转化率 | 相邻流失率 |
|---|---:|---:|---:|
| 主页 | 100,000 | - | - |
| 列表页 | 73,894 | 73.894% | 26.106% |
| 商品页 | 49,618 | 67.148% | 32.852% |
| 支付页 | 6,862 | 13.830% | 86.170% |
| 确认页 | 2,404 | 35.034% | 64.966% |

整体确认转化率：`2,404 / 100,000 = 2.404%`。

### 11.2 重点分群

| 维度 | 分组 | 确认转化率 |
|---|---|---:|
| 用户类型 | returning / new | 2.835% / 1.469% |
| 设备 | desktop / mobile | 2.605% / 2.275% |
| 来源 | Direct / Ads / Seo | 3.031% / 1.650% / 1.549% |
| 年龄 | 17-20 / 21-25 / 26-30 | 4.059% / 3.539% / 2.705% |
| 访问深度 | pages 16+ | 29.531% |

以上结果只描述当前数据集中的相关关系，不应直接解释为因果关系。

## 12. 常见问题

### 12.1 `hdfs: command not found`

不要切换 root。执行：

```bash
source /home/hadoop/.bashrc
echo "$HADOOP_HOME"
```

### 12.2 `Could not find or load main class ... MRAppMaster`

确保设置：

```bash
export HADOOP_MAPRED_HOME="$HADOOP_HOME"
MAPRED_CP="$(mapred classpath)"
```

并在提交作业时传入：

```bash
-D "mapreduce.application.classpath=$MAPRED_CP"
```

### 12.3 `The auxService:mapreduce_shuffle does not exist`

在 `yarn-site.xml` 中配置 `mapreduce_shuffle`，然后重启 YARN。参见第 6.2 节。

### 12.4 `Container ... beyond the 'VIRTUAL' memory limit`

在教学虚拟机中关闭虚拟内存检查，或增大虚拟内存比例并降低 JVM 堆大小。参见第 6.2 节。

### 12.5 输出目录已存在

```bash
hdfs dfs -rm -r -f /user/hadoop/user_behavior/output
```

只删除本项目目录，不要删除 `/user` 或其他用户目录。

### 12.6 图表未生成

```bash
python3 -m pip install --user matplotlib
python3 tools/generate_charts.py user_behavior.csv charts
python3 tools/visualize_results.py
python3 tools/visualize_dimension.py
```

## 13. 结果与提交物

建议最终提交：

- 完整 Maven 源码；
- `target/user-behavior-analysis-1.0.0.jar`；
- 原始数据或和鲸数据集链接；
- HDFS 导出的四类 `part-r-*` 文件；
- `charts/` 中的图表；
- 15 张实验过程截图；
- `README.md`；
- 《大数据开发基础》期末作品报告。

## 14. 参考资料与致谢

- 数据来源：和鲸社区数据集，<https://www.heywhale.com/mw/dataset/66741e3249250a6d22014647>
- Apache Hadoop 3.3.4 Documentation：<https://hadoop.apache.org/docs/r3.3.4/>
- Apache MapReduce Tutorial：<https://hadoop.apache.org/docs/r3.3.4/hadoop-mapreduce-client/hadoop-mapreduce-client-core/MapReduceTutorial.html>
- Apache Maven Guides：<https://maven.apache.org/guides/>
- 项目组织形式参考工作区中的“电影网站用户影评”课程案例；本项目的数据、指标、代码和实验结果均围绕电商用户行为分析重新设计。

感谢和鲸社区的数据分享，以及课程提供的 Hadoop 分布式集群与 MapReduce 项目示例。

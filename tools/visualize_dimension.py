from pathlib import Path
import csv
from collections import defaultdict
import matplotlib.pyplot as plt

plt.rcParams["font.sans-serif"] = ["Microsoft YaHei", "SimHei", "DejaVu Sans"]
plt.rcParams["axes.unicode_minus"] = False

root = Path(__file__).resolve().parents[1]
data = root / "user_behavior.csv"

source = defaultdict(lambda: [0, 0])
device = defaultdict(lambda: [0, 0])
with data.open(encoding="utf-8-sig", newline="") as f:
    for row in csv.DictReader(f):
        ok = int(row["confirmation_page"])
        source[row["source"]][0] += 1
        source[row["source"]][1] += ok
        device[row["device"]][0] += 1
        device[row["device"]][1] += ok

source_names = ["Direct", "Seo", "Ads"]
device_names = ["desktop", "mobile"]
source_rates = [source[x][1] * 100 / source[x][0] for x in source_names]
device_rates = [device[x][1] * 100 / device[x][0] for x in device_names]

fig, axes = plt.subplots(1, 2, figsize=(12, 5.8), sharey=True)
fig.suptitle("不同来源渠道与访问设备的确认转化率", fontsize=19, weight="bold")

def draw(ax, names, rates, title, color):
    bars = ax.bar(names, rates, color=color, width=0.58)
    ax.set_title(title, fontsize=15, pad=12)
    ax.set_ylabel("确认转化率（%）")
    ax.set_ylim(0, 3.6)
    ax.grid(axis="y", linestyle="--", alpha=0.25)
    ax.set_axisbelow(True)
    ax.spines["top"].set_visible(False)
    ax.spines["right"].set_visible(False)
    for bar, rate in zip(bars, rates):
        ax.text(bar.get_x() + bar.get_width()/2, rate + 0.08,
                f"{rate:.3f}%", ha="center", fontsize=12, weight="bold")

draw(axes[0], source_names, source_rates, "来源渠道", ["#174F6B", "#3A93B8", "#E39B3B"])
draw(axes[1], device_names, device_rates, "访问设备", ["#247BA0", "#C95454"])
fig.text(0.5, 0.02, "注：确认转化率 = confirmation_page 人数 ÷ 分组访问人数 × 100%",
         ha="center", fontsize=10, color="#4F6270")
fig.tight_layout(rect=[0, 0.05, 1, 0.93])
out = root / "charts" / "dimension_conversion.png"
fig.savefig(out, dpi=200, bbox_inches="tight")
print(out)

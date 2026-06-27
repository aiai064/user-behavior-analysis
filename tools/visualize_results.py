from pathlib import Path
import matplotlib.pyplot as plt

plt.rcParams["font.sans-serif"] = ["Microsoft YaHei", "SimHei", "DejaVu Sans"]
plt.rcParams["axes.unicode_minus"] = False

stages = ["主页", "列表页", "商品页", "支付页", "确认页"]
counts = [100000, 73894, 49618, 6862, 2404]
rates = [counts[i] / counts[i - 1] * 100 for i in range(1, len(counts))]

fig, ax = plt.subplots(figsize=(12, 6.8))
colors = ["#174F6B", "#247BA0", "#3A93B8", "#E39B3B", "#C95454"]
bars = ax.bar(stages, counts, color=colors, width=0.64)

ax.set_title("电商用户五级访问漏斗与相邻转化率", fontsize=19, weight="bold", pad=18)
ax.set_ylabel("访问人数", fontsize=12)
ax.grid(axis="y", linestyle="--", alpha=0.25)
ax.set_axisbelow(True)

for bar, count in zip(bars, counts):
    ax.text(bar.get_x() + bar.get_width() / 2, count + 1800,
            f"{count:,} 人", ha="center", va="bottom", fontsize=11, weight="bold")

for i, rate in enumerate(rates, start=1):
    x = (i - 0.5)
    y = max(counts[i - 1], counts[i]) * 0.56
    ax.annotate(f"相邻转化率\n{rate:.3f}%", xy=(x, y), ha="center", va="center",
                fontsize=10, color="#6A3906",
                bbox=dict(boxstyle="round,pad=0.35", facecolor="#FFF1D6", edgecolor="#D99A2B"))

ax.text(0.99, 0.96, "整体确认转化率：2.404%", transform=ax.transAxes,
        ha="right", va="top", fontsize=12, weight="bold", color="#A12A2A",
        bbox=dict(boxstyle="round,pad=0.4", facecolor="#FDECEC", edgecolor="#C95454"))

ax.spines["top"].set_visible(False)
ax.spines["right"].set_visible(False)
fig.tight_layout()
out = Path(__file__).resolve().parents[1] / "charts" / "funnel.png"
out.parent.mkdir(parents=True, exist_ok=True)
fig.savefig(out, dpi=200, bbox_inches="tight")
print(out)

#!/usr/bin/env python3
import csv,collections,pathlib,sys
import matplotlib.pyplot as plt
plt.rcParams["font.sans-serif"]=["SimHei","Microsoft YaHei","DejaVu Sans"];plt.rcParams["axes.unicode_minus"]=False
def rate(rows,key):
    d=collections.defaultdict(lambda:[0,0])
    for r in rows:d[r[key]][0]+=1;d[r[key]][1]+=int(r["confirmation_page"])
    return {k:v[1]*100/v[0] for k,v in d.items()}
def bar(data,title,name,out):
    x=list(data);y=[data[k] for k in x];plt.figure(figsize=(9,5));plt.bar(x,y,color="#2d7ea6");plt.title(title);plt.ylabel("Conversion rate (%)");plt.xticks(rotation=25);plt.tight_layout();plt.savefig(out/name,dpi=180);plt.close()
def main():
    if len(sys.argv)!=3:raise SystemExit("用法: python3 tools/generate_charts.py <CSV> <图表目录>")
    out=pathlib.Path(sys.argv[2]);out.mkdir(parents=True,exist_ok=True)
    with open(sys.argv[1],encoding="utf-8-sig",newline="") as f:rows=list(csv.DictReader(f))
    stages=["home_page","listing_page","product_page","payment_page","confirmation_page"];vals=[sum(int(r[k]) for r in rows) for k in stages]
    plt.figure(figsize=(9,5));plt.bar(stages,vals,color="#2d7ea6");plt.title("Five-stage conversion funnel");plt.ylabel("Visits");plt.xticks(rotation=20);plt.tight_layout();plt.savefig(out/"funnel.png",dpi=180);plt.close()
    bar(rate(rows,"source"),"Source conversion","source_conversion.png",out);bar(rate(rows,"device"),"Device conversion","device_conversion.png",out)
    def age(r):
        a=int(r["age"]);return "ABNORMAL" if a>100 else "17-20" if a<=20 else "21-25" if a<=25 else "26-30" if a<=30 else "31-40" if a<=40 else "41-50" if a<=50 else "51+"
    def pages(r):
        n=int(r["total_pages_visited"]);return "1-3" if n<=3 else "4-6" if n<=6 else "7-10" if n<=10 else "11-15" if n<=15 else "16+"
    for r in rows:r["age_bucket"]=age(r);r["page_bucket"]=pages(r)
    bar(rate(rows,"age_bucket"),"Age conversion","age_conversion.png",out);bar(rate(rows,"page_bucket"),"Visit-depth conversion","engagement_conversion.png",out)
    print("已生成5张图:",out)
if __name__=="__main__":main()

#!/usr/bin/env python3
import csv, pathlib, sys
STAGES=["home_page","listing_page","product_page","payment_page","confirmation_page"]
EXPECTED={"home_page":100000,"listing_page":73894,"product_page":49618,"payment_page":6862,"confirmation_page":2404}
def csv_counts(path):
    c={k:0 for k in STAGES}; rows=0
    with open(path,encoding="utf-8-sig",newline="") as f:
        for r in csv.DictReader(f):
            rows+=1
            for k in STAGES:c[k]+=int(r[k])
    return rows,c
def hadoop_counts(folder):
    c={}
    for p in pathlib.Path(folder).glob("part-r-*"):
        for line in p.read_text(encoding="utf-8").splitlines():
            k,v=line.split("\t",1);c[k]=int(v)
    return c
def main():
    if len(sys.argv)!=3:raise SystemExit("用法: python3 tools/verify_results.py <CSV> <导出的funnel目录>")
    rows,local=csv_counts(sys.argv[1]);remote=hadoop_counts(sys.argv[2]);ok=rows==100000 and local==EXPECTED and remote==EXPECTED
    print("CSV行数:",rows);print("Python基准:",local);print("Hadoop结果:",remote);print("PASS" if ok else "FAIL")
    raise SystemExit(0 if ok else 1)
if __name__=="__main__":main()

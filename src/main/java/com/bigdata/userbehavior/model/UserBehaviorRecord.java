package com.bigdata.userbehavior.model;

public final class UserBehaviorRecord {
  public final int newUser, age, totalPages, home, listing, product, payment, confirmation;
  public final String sex, market, device, os, source;

  private UserBehaviorRecord(
      int n,
      int a,
      String s,
      String m,
      String d,
      String o,
      String src,
      int pages,
      int h,
      int l,
      int p,
      int pay,
      int c) {
    newUser = n;
    age = a;
    sex = norm(s);
    market = norm(m);
    device = norm(d);
    os = norm(o);
    source = norm(src);
    totalPages = pages;
    home = h;
    listing = l;
    product = p;
    payment = pay;
    confirmation = c;
  }

  public static UserBehaviorRecord parse(String line) {
    String[] x = line.split(",", -1);
    if (x.length != 13) throw new IllegalArgumentException("字段数不是13: " + x.length);
    return new UserBehaviorRecord(
        i(x[0]), i(x[1]), x[2], x[3], x[4], x[5], x[6], i(x[7]), i(x[8]), i(x[9]), i(x[10]),
        i(x[11]), i(x[12]));
  }

  private static int i(String s) {
    return Integer.parseInt(s.trim());
  }

  private static String norm(String s) {
    s = s.trim();
    return s.isEmpty() || "0".equals(s) ? "UNKNOWN" : s;
  }

  public static boolean isHeader(String line) {
    return line.startsWith("new_user,");
  }

  public String userType() {
    return newUser == 1 ? "new" : "returning";
  }

  public String ageBucket() {
    if (age > 100) return "ABNORMAL";
    if (age <= 20) return "17-20";
    if (age <= 25) return "21-25";
    if (age <= 30) return "26-30";
    if (age <= 40) return "31-40";
    if (age <= 50) return "41-50";
    return "51+";
  }

  public String pageBucket() {
    if (totalPages <= 3) return "1-3";
    if (totalPages <= 6) return "4-6";
    if (totalPages <= 10) return "7-10";
    if (totalPages <= 15) return "11-15";
    return "16+";
  }
}

package com.bigdata.userbehavior;

import com.bigdata.userbehavior.job.*;
import org.apache.hadoop.conf.*;
import org.apache.hadoop.fs.*;
import org.apache.hadoop.util.*;

public class UserBehaviorDriver extends Configured implements Tool {
  public int run(String[] a) throws Exception {
    if (a.length != 3) {
      System.err.println("用法: <quality|funnel|dimension|engagement|all> <input> <output>");
      return 2;
    }
    String mode = a[0], in = a[1], out = a[2];
    FileSystem fs = FileSystem.get(getConf());
    Path base = new Path(out);
    if (fs.exists(base)) {
      System.err.println("输出目录已存在，请先删除: " + out);
      return 3;
    }
    boolean ok = true;
    if ("quality".equals(mode) || "all".equals(mode))
      ok = DataQualityJob.run(getConf(), in, out + "/quality");
    if (ok && ("funnel".equals(mode) || "all".equals(mode)))
      ok = FunnelAnalysisJob.run(getConf(), in, out + "/funnel");
    if (ok && ("dimension".equals(mode) || "all".equals(mode)))
      ok = DimensionConversionJob.run(getConf(), in, out + "/dimension");
    if (ok && ("engagement".equals(mode) || "all".equals(mode)))
      ok = EngagementConversionJob.run(getConf(), in, out + "/engagement");
    if (!"all".equals(mode)
        && !"quality".equals(mode)
        && !"funnel".equals(mode)
        && !"dimension".equals(mode)
        && !"engagement".equals(mode)) {
      System.err.println("未知模式: " + mode);
      return 2;
    }
    return ok ? 0 : 1;
  }

  public static void main(String[] a) throws Exception {
    System.exit(ToolRunner.run(new Configuration(), new UserBehaviorDriver(), a));
  }
}

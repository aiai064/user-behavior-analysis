package com.bigdata.userbehavior.job;

import com.bigdata.userbehavior.model.UserBehaviorRecord;
import java.io.IOException;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.*;
import org.apache.hadoop.mapreduce.*;
import org.apache.hadoop.mapreduce.lib.input.FileInputFormat;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;

public class EngagementConversionJob {
  public static class M extends Mapper<LongWritable, Text, Text, Text> {
    public void map(LongWritable k, Text v, Context c) throws IOException, InterruptedException {
      String s = v.toString();
      if (UserBehaviorRecord.isHeader(s)) return;
      try {
        UserBehaviorRecord r = UserBehaviorRecord.parse(s);
        String val = "1," + r.confirmation;
        c.write(new Text("age=" + r.ageBucket()), new Text(val));
        c.write(new Text("pages=" + r.pageBucket()), new Text(val));
      } catch (Exception ignored) {
      }
    }
  }

  public static class R extends Reducer<Text, Text, Text, Text> {
    public void reduce(Text k, Iterable<Text> vs, Context c)
        throws IOException, InterruptedException {
      long visits = 0, confirm = 0;
      for (Text v : vs) {
        String[] x = v.toString().split(",");
        visits += Long.parseLong(x[0]);
        confirm += Long.parseLong(x[1]);
      }
      c.write(
          k,
          new Text(
              String.format(
                  "visits=%d\tconfirmations=%d\tconversion=%.3f%%",
                  visits, confirm, confirm * 100.0 / visits)));
    }
  }

  public static boolean run(Configuration conf, String in, String out) throws Exception {
    Job j = Job.getInstance(conf, "04-engagement-conversion");
    j.setJarByClass(EngagementConversionJob.class);
    j.setMapperClass(M.class);
    j.setReducerClass(R.class);
    j.setMapOutputKeyClass(Text.class);
    j.setMapOutputValueClass(Text.class);
    j.setOutputKeyClass(Text.class);
    j.setOutputValueClass(Text.class);
    FileInputFormat.addInputPath(j, new Path(in));
    FileOutputFormat.setOutputPath(j, new Path(out));
    return j.waitForCompletion(true);
  }
}

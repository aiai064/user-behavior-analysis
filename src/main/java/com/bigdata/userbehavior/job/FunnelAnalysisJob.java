package com.bigdata.userbehavior.job;

import com.bigdata.userbehavior.model.UserBehaviorRecord;
import java.io.IOException;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.*;
import org.apache.hadoop.mapreduce.*;
import org.apache.hadoop.mapreduce.lib.input.FileInputFormat;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;

public class FunnelAnalysisJob {
  public static class M extends Mapper<LongWritable, Text, IntWritable, LongWritable> {
    private final LongWritable one = new LongWritable(1);

    public void map(LongWritable k, Text v, Context c) throws IOException, InterruptedException {
      String s = v.toString();
      if (UserBehaviorRecord.isHeader(s)) return;
      try {
        UserBehaviorRecord r = UserBehaviorRecord.parse(s);
        int[] a = {r.home, r.listing, r.product, r.payment, r.confirmation};
        for (int i = 0; i < a.length; i++) if (a[i] == 1) c.write(new IntWritable(i + 1), one);
      } catch (Exception ignored) {
      }
    }
  }

  public static class Sum extends Reducer<IntWritable, LongWritable, IntWritable, LongWritable> {
    public void reduce(IntWritable k, Iterable<LongWritable> vs, Context c)
        throws IOException, InterruptedException {
      long n = 0;
      for (LongWritable v : vs) n += v.get();
      c.write(k, new LongWritable(n));
    }
  }

  public static class R extends Reducer<IntWritable, LongWritable, Text, LongWritable> {
    private static final String[] N = {
      "", "home_page", "listing_page", "product_page", "payment_page", "confirmation_page"
    };

    public void reduce(IntWritable k, Iterable<LongWritable> vs, Context c)
        throws IOException, InterruptedException {
      long n = 0;
      for (LongWritable v : vs) n += v.get();
      c.write(new Text(N[k.get()]), new LongWritable(n));
    }
  }

  public static boolean run(Configuration conf, String in, String out) throws Exception {
    Job j = Job.getInstance(conf, "02-funnel-analysis");
    j.setJarByClass(FunnelAnalysisJob.class);
    j.setMapperClass(M.class);
    j.setCombinerClass(Sum.class);
    j.setReducerClass(R.class);
    j.setMapOutputKeyClass(IntWritable.class);
    j.setMapOutputValueClass(LongWritable.class);
    j.setOutputKeyClass(Text.class);
    j.setOutputValueClass(LongWritable.class);
    j.setNumReduceTasks(1);
    FileInputFormat.addInputPath(j, new Path(in));
    FileOutputFormat.setOutputPath(j, new Path(out));
    return j.waitForCompletion(true);
  }
}

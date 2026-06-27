package com.bigdata.userbehavior.job;

import com.bigdata.userbehavior.model.UserBehaviorRecord;
import java.io.IOException;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.*;
import org.apache.hadoop.mapreduce.*;
import org.apache.hadoop.mapreduce.lib.input.FileInputFormat;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;

public class DataQualityJob {
  public enum Q {
    TOTAL,
    VALID,
    INVALID,
    UNKNOWN_SEX,
    UNKNOWN_DEVICE,
    UNKNOWN_OS,
    UNKNOWN_SOURCE,
    ABNORMAL_AGE
  }

  public static class M extends Mapper<LongWritable, Text, Text, LongWritable> {
    private static final LongWritable ONE = new LongWritable(1);

    public void map(LongWritable k, Text v, Context c) throws IOException, InterruptedException {
      String line = v.toString();
      if (UserBehaviorRecord.isHeader(line)) return;
      c.getCounter(Q.TOTAL).increment(1);
      try {
        UserBehaviorRecord r = UserBehaviorRecord.parse(line);
        c.getCounter(Q.VALID).increment(1);
        if ("UNKNOWN".equals(r.sex)) c.getCounter(Q.UNKNOWN_SEX).increment(1);
        if ("UNKNOWN".equals(r.device)) c.getCounter(Q.UNKNOWN_DEVICE).increment(1);
        if ("UNKNOWN".equals(r.os)) c.getCounter(Q.UNKNOWN_OS).increment(1);
        if ("UNKNOWN".equals(r.source)) c.getCounter(Q.UNKNOWN_SOURCE).increment(1);
        if (r.age > 100) c.getCounter(Q.ABNORMAL_AGE).increment(1);
        c.write(new Text("valid"), ONE);
      } catch (Exception e) {
        c.getCounter(Q.INVALID).increment(1);
        c.write(new Text("invalid"), ONE);
      }
    }
  }

  public static class R extends Reducer<Text, LongWritable, Text, LongWritable> {
    public void reduce(Text k, Iterable<LongWritable> vs, Context c)
        throws IOException, InterruptedException {
      long n = 0;
      for (LongWritable v : vs) n += v.get();
      c.write(k, new LongWritable(n));
    }
  }

  public static boolean run(Configuration conf, String in, String out) throws Exception {
    Job j = Job.getInstance(conf, "01-data-quality");
    j.setJarByClass(DataQualityJob.class);
    j.setMapperClass(M.class);
    j.setCombinerClass(R.class);
    j.setReducerClass(R.class);
    j.setOutputKeyClass(Text.class);
    j.setOutputValueClass(LongWritable.class);
    FileInputFormat.addInputPath(j, new Path(in));
    FileOutputFormat.setOutputPath(j, new Path(out));
    return j.waitForCompletion(true);
  }
}

package com.example.controller;

import com.example.DocumentSimilarityMapper;
import com.example.DocumentSimilarityReducer;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.lib.input.FileInputFormat;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;

public class DocumentSimilarityDriver {
    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("Usage: DocumentSimilarityDriver <input> <output>");
            System.err.println("args[0]=" + (args.length > 0 ? args[0] : "MISSING"));
            System.err.println("args[1]=" + (args.length > 1 ? args[1] : "MISSING"));
            System.exit(-1);
        }
        System.err.println("INPUT:  " + args[0]);
        System.err.println("OUTPUT: " + args[1]);
        Configuration conf = new Configuration();
        Job job = Job.getInstance(conf, "Document Similarity");
        job.setJarByClass(DocumentSimilarityDriver.class);
        job.setMapperClass(DocumentSimilarityMapper.class);
        job.setReducerClass(DocumentSimilarityReducer.class);
        job.setMapOutputKeyClass(Text.class);
        job.setMapOutputValueClass(Text.class);
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(Text.class);
        FileInputFormat.addInputPath(job, new Path(args[0]));
        FileOutputFormat.setOutputPath(job, new Path(args[1]));
        System.exit(job.waitForCompletion(true) ? 0 : 1);
    }
}

package com.example;

import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Reducer;
import java.io.IOException;
import java.util.*;

public class DocumentSimilarityReducer extends Reducer<Text, Text, Text, Text> {
    private Map<String, int[]> pairCounts = new HashMap<>();
    private Map<String, Set<String>> docWordSets = new HashMap<>();

    @Override
    protected void reduce(Text key, Iterable<Text> values, Context context)
            throws IOException, InterruptedException {
        String word = key.toString();
        List<String> docs = new ArrayList<>();
        for (Text val : values) docs.add(val.toString());
        for (String doc : docs)
            docWordSets.computeIfAbsent(doc, k -> new HashSet<>()).add(word);
        Collections.sort(docs);
        for (int i = 0; i < docs.size(); i++)
            for (int j = i + 1; j < docs.size(); j++) {
                String pairKey = docs.get(i) + "," + docs.get(j);
                pairCounts.computeIfAbsent(pairKey, k -> new int[]{0})[0]++;
            }
    }

    @Override
    protected void cleanup(Context context) throws IOException, InterruptedException {
        for (Map.Entry<String, int[]> entry : pairCounts.entrySet()) {
            String pairKey = entry.getKey();
            int intersection = entry.getValue()[0];
            String[] docs = pairKey.split(",");
            Set<String> unionSet = new HashSet<>(docWordSets.getOrDefault(docs[0], new HashSet<>()));
            unionSet.addAll(docWordSets.getOrDefault(docs[1], new HashSet<>()));
            double jaccard = unionSet.isEmpty() ? 0.0 : (double) intersection / unionSet.size();
            context.write(new Text(docs[0] + ", " + docs[1]),
                          new Text(String.format("Similarity: %.2f", jaccard)));
        }
    }
}

# Assignment 2: Document Similarity using MapReduce

**Name:** LAKSHMI VAISHNAV REDDY DANDU

**Student ID:** 801411660

## Approach and Implementation

### Mapper Design

The Mapper class reads each line from the input file where each line represents one document in the format `DocumentName word1 word2 word3 ...`. The input key-value pair is `(Object key, Text value)` where the key is the byte offset (ignored) and the value is the full text line.

The Mapper splits the line on whitespace, treats the first token as the document name, and collects all remaining tokens into a `HashSet` after lowercasing and removing non-alphanumeric characters. Using a HashSet ensures only unique words per document are processed.

The output key-value pair is `(Text word, Text documentName)`. For every unique word found in a document, the Mapper emits that word as the key and the document name as the value. This helps the overall problem by allowing the shuffle/sort phase to group all documents containing the same word together, which the Reducer then uses to identify shared words between document pairs.

### Reducer Design

The Reducer receives `(Text word, Iterable<Text> documentNames)` as its input key-value pair — a word and the list of all documents that contain it.

For each word, the Reducer collects the document list, stores the word in each document's word set inside a `Map<String, Set<String>>`, and increments the intersection count for every pair of documents sharing that word using a `Map<String, int[]>`.

The final Jaccard Similarity is calculated in the `cleanup()` method after all `reduce()` calls complete. For each document pair, the union is computed by merging both documents' word sets using `HashSet.addAll()`, then:

```
Jaccard(A, B) = |A ∩ B| / |A ∪ B|
```

The final output key-value pair is `(Text "DocA, DocB", Text "Similarity: 0.XX")`.

### Overall Data Flow

The input file is stored in HDFS where each line is one document. The Mapper reads each line, extracts the document name and unique words, and emits `(word → documentName)` pairs for every unique word. The shuffle and sort phase groups all document names under their shared word key. The Reducer processes each word and its list of documents, accumulating intersection counts for document pairs. After all words are processed, the `cleanup()` method computes the union for each pair and calculates the final Jaccard Similarity score, which is written to the output file in HDFS.

---

## Setup and Execution

### 1. **Start the Hadoop Cluster**

Run the following command to start the Hadoop cluster:

```bash
docker compose up -d
```

### 2. **Build the Code**

Build the code using Maven:

```bash
mvn clean package
```

### 3. **Copy JAR to Docker Container**

Copy the JAR file to the Hadoop ResourceManager container:

```bash
docker cp target/DocumentSimilarity-0.0.1-SNAPSHOT.jar resourcemanager:/opt/hadoop-3.2.1/share/hadoop/mapreduce/DocsimFinal.jar
```

### 4. **Move Dataset to Docker Container**

Copy the dataset to the Hadoop ResourceManager container:

```bash
docker cp shared-folder/input/data/input.txt resourcemanager:/opt/hadoop-3.2.1/share/hadoop/mapreduce/
```

### 5. **Connect to Docker Container**

Access the Hadoop ResourceManager container:

```bash
docker exec -it resourcemanager /bin/bash
```

Navigate to the Hadoop directory:

```bash
cd /opt/hadoop-3.2.1/share/hadoop/mapreduce/
```

### 6. **Set Up HDFS**

Create a folder in HDFS for the input dataset:

```bash
hadoop fs -mkdir -p /input/data
```

Copy the input dataset to the HDFS folder:

```bash
hadoop fs -put ./input.txt /input/data
```

### 7. **Execute the MapReduce Job**

Run the MapReduce job using the following command:

```bash
hadoop jar /opt/hadoop-3.2.1/share/hadoop/mapreduce/DocsimFinal.jar /input/data/input.txt /results
```

### 8. **View the Output**

To view the output of the MapReduce job:

```bash
hadoop fs -cat /results/*
```

### 9. **Copy Output from HDFS to Local OS**

1. Copy from HDFS to container:
    ```bash
    hdfs dfs -get /results /opt/hadoop-3.2.1/share/hadoop/mapreduce/
    exit
    ```

2. Copy from container to local machine:
    ```bash
    mkdir -p shared-folder/output
    docker cp resourcemanager:/opt/hadoop-3.2.1/share/hadoop/mapreduce/results/ shared-folder/output/
    ```

3. Commit and push to your repo so that we can see your output.

---

## Challenges and Solutions

**Challenge 1 — Choosing the right MapReduce design:** Initially it was unclear how to structure the Mapper to support pair-wise comparison without knowing all documents upfront. After analysis, I realized emitting `(word → documentName)` allows the shuffle phase to naturally group documents by shared words, making pair generation straightforward in the Reducer.

**Challenge 2 — Handling duplicate words per document:** The same word could appear multiple times in a document, which would incorrectly inflate the intersection count. This was resolved by using a `HashSet` in the Mapper to ensure only unique words are emitted per document.

**Challenge 3 — Computing union correctly across reduce calls:** The union cannot be computed inside `reduce()` because not all words are seen at that point. The solution was to store each document's complete word set in memory and compute the union in the `cleanup()` method after all reduce calls are finished.

**Challenge 4 — Docker container platform warnings:** Running the Hadoop Docker images on a Mac with Apple Silicon (ARM architecture) produced platform mismatch warnings since the images were built for linux/amd64. These warnings were safely ignored as the containers still ran correctly under emulation.

**Challenge 5 — HDFS output directory conflict:** When re-running the MapReduce job, Hadoop throws an error if the output directory already exists in HDFS. This was resolved by either deleting the existing output directory with `hadoop fs -rm -r /results` before re-running, or using a different output directory name each time.

---

## Sample Input

**Input from `input.txt`**
```
DocA machine learning algorithms are used for data analysis
DocB deep learning and neural networks process large data sets
DocC data mining techniques extract patterns from databases
DocD artificial intelligence includes machine learning and deep learning
```

## Sample Output

**Expected Output**
```
DocA, DocB	Similarity: 0.13
DocA, DocC	Similarity: 0.07
DocA, DocD	Similarity: 0.15
DocB, DocC	Similarity: 0.07
DocB, DocD	Similarity: 0.23
```

## Obtained Output

**Actual output from `part-r-00000`**
```
DocA, DocB	Similarity: 0.13
DocA, DocC	Similarity: 0.07
DocA, DocD	Similarity: 0.15
DocB, DocC	Similarity: 0.07
DocB, DocD	Similarity: 0.23
```

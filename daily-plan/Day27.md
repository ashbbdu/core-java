# Day 27 — File Handling: File, BufferedReader & NIO
**Phase 9 | Time: 30–45 mins**

---

## Overview

Java provides three main approaches to file I/O:
1. **Classic I/O** — `File`, `FileReader`, `BufferedReader`, `FileWriter`
2. **NIO (New I/O)** — `Path`, `Files`, `Paths` (Java 7+) — modern, preferred
3. **NIO.2 with Streams** — Files + Stream API (Java 8+) — most expressive

---

## 1. Classic I/O

### Reading a File

```java
import java.io.*;

// Reading line by line
try (BufferedReader reader = new BufferedReader(new FileReader("data.txt"))) {
    String line;
    while ((line = reader.readLine()) != null) {
        System.out.println(line);
    }
} catch (IOException e) {
    System.err.println("Error reading file: " + e.getMessage());
}
```

**Always use `BufferedReader`** — it reads in chunks (8KB default), much faster than reading character by character.

### Writing to a File

```java
// Writing
try (BufferedWriter writer = new BufferedWriter(new FileWriter("output.txt"))) {
    writer.write("Line 1");
    writer.newLine();
    writer.write("Line 2");
} catch (IOException e) {
    e.printStackTrace();
}

// Appending (true = append mode)
try (BufferedWriter writer = new BufferedWriter(new FileWriter("log.txt", true))) {
    writer.write(LocalDateTime.now() + " - Application started");
    writer.newLine();
}
```

### PrintWriter (convenient for line-based writing)

```java
try (PrintWriter pw = new PrintWriter(new FileWriter("report.txt"))) {
    pw.println("Report generated: " + LocalDate.now());
    pw.printf("Total users: %d%n", 1234);
    pw.println("---");
}
```

---

## 2. File Class — Filesystem Operations

```java
import java.io.File;

File file = new File("data/config.txt");

// Check existence
System.out.println(file.exists());       // true/false
System.out.println(file.isFile());       // is it a file?
System.out.println(file.isDirectory());  // is it a directory?

// File info
System.out.println(file.getName());          // config.txt
System.out.println(file.getParent());        // data
System.out.println(file.getAbsolutePath());  // /home/user/data/config.txt
System.out.println(file.length());           // size in bytes

// Create directory
new File("logs").mkdir();            // create one level
new File("logs/2026/may").mkdirs();  // create all levels

// List files in directory
File dir = new File(".");
String[] files = dir.list();            // names
File[]   fileList = dir.listFiles();    // File objects

// Delete
file.delete();

// Rename/move
file.renameTo(new File("data/config_backup.txt"));
```

---

## 3. NIO — java.nio.file (Preferred Modern Approach)

```java
import java.nio.file.*;
import java.util.List;

Path path = Paths.get("data.txt");
// or
Path path2 = Path.of("data", "config.txt");  // Java 11+
```

### Reading Files

```java
// Read all lines into a List
List<String> lines = Files.readAllLines(Path.of("data.txt"));
lines.forEach(System.out::println);

// Read entire file as String
String content = Files.readString(Path.of("config.json"));  // Java 11+

// Read as bytes
byte[] bytes = Files.readAllBytes(Path.of("image.png"));
```

### Writing Files

```java
// Write list of lines
List<String> lines = Arrays.asList("Line 1", "Line 2", "Line 3");
Files.write(Path.of("output.txt"), lines);

// Write string
Files.writeString(Path.of("report.txt"), "Hello World\n", StandardOpenOption.CREATE);

// Append
Files.writeString(Path.of("log.txt"),
    "New log entry\n",
    StandardOpenOption.APPEND, StandardOpenOption.CREATE);
```

### Copy, Move, Delete

```java
Path source = Path.of("original.txt");
Path dest   = Path.of("copy.txt");

Files.copy(source, dest);                                   // copy
Files.copy(source, dest, StandardCopyOption.REPLACE_EXISTING);  // overwrite if exists
Files.move(source, Path.of("moved.txt"));                   // move/rename
Files.delete(Path.of("old.txt"));
Files.deleteIfExists(Path.of("maybe.txt"));                 // no exception if not found
```

### Checking Files

```java
Path p = Path.of("data.txt");
Files.exists(p);
Files.notExists(p);
Files.isRegularFile(p);
Files.isDirectory(p);
Files.size(p);  // bytes
```

---

## 4. Streaming Lines (Java 8+) — Best for Large Files

```java
// Files.lines() returns Stream<String> — processes lazily (line by line)
// Great for large files — doesn't load everything into memory at once

try (Stream<String> lines = Files.lines(Path.of("bigfile.txt"))) {
    long count = lines
        .filter(line -> line.contains("ERROR"))
        .count();
    System.out.println("Error lines: " + count);
}
```

```java
// Word frequency from a file
try (Stream<String> lines = Files.lines(Path.of("text.txt"))) {
    Map<String, Long> wordFreq = lines
        .flatMap(line -> Arrays.stream(line.split("\\s+")))
        .map(String::toLowerCase)
        .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

    wordFreq.entrySet().stream()
        .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
        .limit(10)
        .forEach(e -> System.out.println(e.getKey() + ": " + e.getValue()));
}
```

---

## 5. Walking Directories

```java
// List all .java files recursively
try (Stream<Path> paths = Files.walk(Path.of("src"))) {
    paths.filter(p -> p.toString().endsWith(".java"))
         .forEach(System.out::println);
}

// Files.find() — like walk but with a filter built in
try (Stream<Path> files = Files.find(Path.of("."), 5,
        (path, attr) -> attr.isRegularFile() && path.toString().endsWith(".txt"))) {
    files.forEach(System.out::println);
}
```

---

## 6. Temporary Files

```java
// Create temp file
Path temp = Files.createTempFile("upload_", ".tmp");
System.out.println(temp);  // /tmp/upload_1234567890.tmp

// Create temp directory
Path tempDir = Files.createTempDirectory("processing_");

// delete on JVM exit
temp.toFile().deleteOnExit();
```

---

## Today's Practice (10 mins)

```java
public class FilePractice {
    public static void main(String[] args) throws IOException {
        // 1. Create a file and write some data
        Path file = Path.of("students.txt");
        List<String> students = Arrays.asList("Alice,95", "Bob,87", "Charlie,92", "Diana,78");
        Files.write(file, students);

        // 2. Read it back, parse, and find average score
        double avg = Files.lines(file)
            .map(line -> line.split(","))
            .mapToInt(parts -> Integer.parseInt(parts[1]))
            .average()
            .orElse(0.0);

        System.out.println("Average score: " + avg);  // 88.0

        // 3. Find top scorer
        String top = Files.lines(file)
            .max(Comparator.comparingInt(line -> Integer.parseInt(line.split(",")[1])))
            .orElse("none");

        System.out.println("Top scorer: " + top);  // Alice,95

        // 4. Append a new student
        Files.writeString(file, "\nEve,99", StandardOpenOption.APPEND);

        // 5. Count lines
        long count = Files.lines(file).count();
        System.out.println("Total students: " + count);  // 5
    }
}
```

---

## Spring Boot Connection
- `@Value("classpath:config.json")` + `Resource` to read files from classpath
- `MultipartFile` for file upload — `file.transferTo(Path.of(...))`
- Spring Batch reads large CSV files using line readers
- Log files managed by Logback/Log4j use file appenders
- `Files.createTempFile()` for processing uploaded files before saving

---

## Key Takeaways
- `BufferedReader` for classic I/O — always wrap in try-with-resources
- `Files.readAllLines()` for small files; `Files.lines()` stream for large files
- NIO `Files` + `Path` = modern, cleaner API — prefer over `File`/`FileReader`
- `Files.lines()` is lazy — memory-efficient for large files
- `Files.walk()` for directory traversal

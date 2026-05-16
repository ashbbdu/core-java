# Day 37 — String Handling & Common Java APIs
**Supporting Topic | Time: 30–45 mins**

---

## Why Strings Today?

Strings are everywhere in Spring Boot — URL paths, JSON keys, config values, error messages, query parameters. Mastering String APIs saves you from bugs and verbose code.

---

## 1. String Fundamentals

```java
// String is immutable — every operation returns a NEW string
String s = "Hello";
s.toUpperCase();           // s is still "Hello"
String upper = s.toUpperCase();  // "HELLO" stored separately

// String pool
String a = "hello";  // from pool
String b = "hello";  // reuses pool
String c = new String("hello");  // new heap object

System.out.println(a == b);        // true (same pool reference)
System.out.println(a == c);        // false (different object)
System.out.println(a.equals(c));   // true (same content)

// ALWAYS use equals() for String comparison!
```

---

## 2. Essential String Methods

```java
String s = "  Hello, World!  ";

// Case
s.toUpperCase();      // "  HELLO, WORLD!  "
s.toLowerCase();      // "  hello, world!  "

// Trim/Strip
s.trim();             // "Hello, World!" (removes leading/trailing whitespace)
s.strip();            // Same, but Unicode-aware (Java 11+)
s.stripLeading();     // "Hello, World!  "
s.stripTrailing();    // "  Hello, World!"

// Check content
s.contains("World");  // true
s.startsWith("  H");  // true
s.endsWith("!  ");    // true
s.isEmpty();          // false
s.isBlank();          // false (Java 11+) — checks if only whitespace
"  ".isBlank();       // true

// Length and access
s.length();           // 17
s.charAt(2);          // 'H'
s.indexOf("World");   // 9
s.lastIndexOf("l");   // 12

// Substring
s.substring(2);       // "Hello, World!  " (from index 2 to end)
s.substring(2, 7);    // "Hello" (index 2 inclusive to 7 exclusive)

// Replace
s.replace("World", "Java");        // "  Hello, Java!  "
s.replaceAll("\\s+", "");          // remove all whitespace (regex)
s.replaceFirst("[aeiou]", "*");    // replace first vowel

// Split
"a,b,c,d".split(",");             // ["a", "b", "c", "d"]
"a,,b".split(",", -1);            // ["a", "", "b"] (keep empty strings)
"hello world".split("\\s+");       // ["hello", "world"]

// Join
String.join(", ", "Alice", "Bob", "Charlie");  // "Alice, Bob, Charlie"
String.join("-", List.of("2024", "01", "15")); // "2024-01-15"

// Compare
"apple".compareTo("banana");   // negative (a < b)
"apple".compareToIgnoreCase("APPLE");  // 0

// Conversion
String.valueOf(42);            // "42"
String.valueOf(3.14);          // "3.14"
Integer.parseInt("42");        // 42
Double.parseDouble("3.14");    // 3.14
```

---

## 3. StringBuilder — When Building Strings in Loops

```java
// BAD — creates many String objects
String result = "";
for (int i = 0; i < 1000; i++) {
    result += i + ",";  // creates new String each iteration!
}

// GOOD — StringBuilder modifies in place
StringBuilder sb = new StringBuilder();
for (int i = 0; i < 1000; i++) {
    sb.append(i).append(",");
}
String result = sb.toString();  // convert once at end
```

```java
StringBuilder sb = new StringBuilder("Hello");
sb.append(" World");          // Hello World
sb.insert(5, ",");            // Hello, World
sb.delete(5, 6);              // Hello World
sb.reverse();                 // dlroW olleH
sb.replace(0, 5, "Goodbye");  // Goodbye olleH

// Method chaining (each returns StringBuilder)
String result = new StringBuilder()
    .append("Name: ")
    .append("Alice")
    .append(", Age: ")
    .append(30)
    .toString();
```

---

## 4. String.format() and printf

```java
String msg = String.format("Hello, %s! You are %d years old.", "Alice", 30);
// "Hello, Alice! You are 30 years old."

String price = String.format("Total: $%.2f", 1234.5);
// "Total: $1234.50"

// Padding
String padded = String.format("%-10s | %5d", "Alice", 95);
// "Alice      |    95"

// Java 15+ Text Blocks
String json = """
    {
        "name": "Alice",
        "age": 30
    }
    """;
```

---

## 5. Regular Expressions — Common Patterns

```java
import java.util.regex.*;

// Test if matches pattern
"alice@email.com".matches("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");  // email
"9876543210".matches("\\d{10}");  // 10 digits

// Find all matches
Pattern pattern = Pattern.compile("\\d+");
Matcher matcher = pattern.matcher("abc 123 def 456");
while (matcher.find()) {
    System.out.println(matcher.group());  // 123, then 456
}

// Common patterns
"^[A-Za-z]+$"     // only letters
"^\\d+$"          // only digits
"\\s+"            // one or more whitespace
"^\\s*$"          // blank string
"[^a-zA-Z0-9]"   // not alphanumeric
```

---

## 6. Comparable and Comparator

```java
// Comparable — natural ordering (class knows how to compare itself)
class Student implements Comparable<Student> {
    String name;
    int grade;

    @Override
    public int compareTo(Student other) {
        return Integer.compare(this.grade, other.grade);  // sort by grade
    }
}

List<Student> students = getStudents();
Collections.sort(students);  // uses compareTo

// Comparator — external, flexible ordering
Comparator<Student> byName  = Comparator.comparing(s -> s.name);
Comparator<Student> byGrade = Comparator.comparingInt(s -> s.grade);
Comparator<Student> byGradeDesc = Comparator.comparingInt(Student::getGrade).reversed();

// Multi-level sorting
Comparator<Student> byGradeThenName = Comparator
    .comparingInt(Student::getGrade)
    .thenComparing(Student::getName);

students.sort(byGradeThenName);
```

---

## 7. Math & Number Utilities

```java
Math.abs(-5);          // 5
Math.max(3, 7);        // 7
Math.min(3, 7);        // 3
Math.pow(2, 10);       // 1024.0
Math.sqrt(16);         // 4.0
Math.ceil(3.2);        // 4.0
Math.floor(3.9);       // 3.0
Math.round(3.5);       // 4
Math.random();         // 0.0 to 1.0

// Random integer in range [min, max]
int rand = (int)(Math.random() * (max - min + 1)) + min;

// Better: java.util.Random
Random random = new Random();
random.nextInt(100);        // 0 to 99
random.nextInt(50, 100);    // 50 to 99 (Java 17+)
random.nextDouble();        // 0.0 to 1.0

// Integer utilities
Integer.parseInt("42");
Integer.toBinaryString(10);  // "1010"
Integer.toHexString(255);    // "ff"
Integer.MAX_VALUE;           // 2147483647
Integer.MIN_VALUE;           // -2147483648
```

---

## Today's Practice (10 mins)

```java
public class StringPractice {
    // 1. Count words in a sentence
    public static int wordCount(String sentence) {
        if (sentence == null || sentence.isBlank()) return 0;
        return sentence.trim().split("\\s+").length;
    }

    // 2. Check if palindrome
    public static boolean isPalindrome(String s) {
        String clean = s.toLowerCase().replaceAll("[^a-z0-9]", "");
        return clean.equals(new StringBuilder(clean).reverse().toString());
    }

    // 3. Reverse words in sentence
    public static String reverseWords(String s) {
        String[] words = s.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = words.length - 1; i >= 0; i--) {
            sb.append(words[i]);
            if (i > 0) sb.append(" ");
        }
        return sb.toString();
    }

    // 4. Capitalize first letter of each word
    public static String titleCase(String s) {
        return Arrays.stream(s.split("\\s+"))
            .map(w -> Character.toUpperCase(w.charAt(0)) + w.substring(1).toLowerCase())
            .collect(Collectors.joining(" "));
    }

    public static void main(String[] args) {
        System.out.println(wordCount("Hello World Java"));  // 3
        System.out.println(isPalindrome("A man a plan a canal Panama"));  // true
        System.out.println(reverseWords("Hello World Java")); // Java World Hello
        System.out.println(titleCase("the quick brown fox"));  // The Quick Brown Fox
    }
}
```

---

## Key Takeaways
- String is immutable — all methods return new Strings; use `StringBuilder` in loops
- Always `equals()` for String comparison, never `==`
- `isBlank()` (Java 11+) checks for null/empty/whitespace
- `String.format()` / `printf` for formatted output
- `Comparator.comparing()` + `thenComparing()` for multi-level sorts
- Know `split`, `join`, `replace`, `substring`, `trim` — used constantly in Spring Boot

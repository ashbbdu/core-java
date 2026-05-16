# Day 1 — Exception Handling: try-catch-finally
**Phase 4 | Time: 30–45 mins**

---

## What is an Exception?

An exception is an **unexpected event** that disrupts normal program flow at runtime.

```
Normal Flow:    method1() → method2() → method3() → done
With Exception: method1() → method2() → 💥 Exception → program crashes (if not handled)
```

Without handling: your Spring Boot API crashes and returns a 500 error.
With handling: you catch it and return a proper 400/404/500 response.

---

## 1. try-catch Block

```java
try {
    // code that might throw an exception
    int result = 10 / 0;
} catch (ArithmeticException e) {
    // code that runs IF that specific exception occurs
    System.out.println("Cannot divide by zero: " + e.getMessage());
}
// program continues here
System.out.println("After try-catch — still running");
```

**Key rule:** If an exception occurs inside `try`, execution jumps immediately to `catch`. Code after the exception line inside `try` is skipped.

---

## 2. Multiple catch Blocks

You can catch different exception types separately:

```java
public static void riskyMethod(String[] arr, int index) {
    try {
        String value = arr[index];
        int number = Integer.parseInt(value);
        int result = 100 / number;
        System.out.println("Result: " + result);
    } catch (ArrayIndexOutOfBoundsException e) {
        System.out.println("Index out of bounds: " + e.getMessage());
    } catch (NumberFormatException e) {
        System.out.println("Not a valid number: " + e.getMessage());
    } catch (ArithmeticException e) {
        System.out.println("Math error: " + e.getMessage());
    }
}
```

**Order matters:** catch more specific exceptions before more general ones.

### Multi-catch (Java 7+)
```java
catch (NumberFormatException | ArithmeticException e) {
    System.out.println("Either format or math error: " + e.getMessage());
}
```

---

## 3. finally Block

`finally` **always runs**, whether an exception happened or not. Used to release resources.

```java
public static void readFile(String path) {
    FileReader reader = null;
    try {
        reader = new FileReader(path);
        // read file...
    } catch (IOException e) {
        System.out.println("File error: " + e.getMessage());
    } finally {
        // always runs — close the resource
        if (reader != null) {
            try { reader.close(); } catch (IOException e) { }
        }
        System.out.println("Finally block ran — resource cleaned up");
    }
}
```

**Three scenarios where finally runs:**
1. No exception — finally runs after try
2. Exception caught — finally runs after catch
3. Exception not caught — finally runs, then exception propagates

**Exception:** `System.exit()` prevents finally from running.

---

## 4. try-with-resources (Java 7+)

Cleaner way to handle resources — automatically closes them:

```java
// resource must implement AutoCloseable
try (FileReader reader = new FileReader("data.txt");
     BufferedReader br = new BufferedReader(reader)) {
    String line = br.readLine();
    System.out.println(line);
} catch (IOException e) {
    System.out.println("Error: " + e.getMessage());
}
// reader and br are automatically closed here — no finally needed
```

Spring Boot uses this pattern internally for database connections.

---

## 5. Exception Hierarchy

```
Throwable
├── Error              ← JVM problems, don't catch these (OutOfMemoryError, StackOverflowError)
└── Exception
    ├── RuntimeException    ← Unchecked (don't need to declare or catch)
    │   ├── NullPointerException
    │   ├── ArrayIndexOutOfBoundsException
    │   ├── ArithmeticException
    │   └── NumberFormatException
    └── IOException         ← Checked (must handle or declare)
        ├── FileNotFoundException
        └── ...
```

---

## 6. Common Exceptions to Know

| Exception | When it occurs |
|-----------|---------------|
| `NullPointerException` | Calling method on null reference |
| `ArrayIndexOutOfBoundsException` | Accessing invalid array index |
| `ArithmeticException` | Division by zero |
| `NumberFormatException` | `Integer.parseInt("abc")` |
| `ClassCastException` | Invalid type cast |
| `StackOverflowError` | Infinite recursion |
| `OutOfMemoryError` | JVM runs out of heap |

---

## Today's Practice (10 mins)

Write a method `safeDivide(int a, int b)` that:
- Returns `a / b` if valid
- Prints a message and returns 0 if `b` is 0
- Always prints "Operation complete" regardless

```java
public class SafeMath {
    public static int safeDivide(int a, int b) {
        try {
            return a / b;
        } catch (ArithmeticException e) {
            System.out.println("Cannot divide by zero");
            return 0;
        } finally {
            System.out.println("Operation complete");
        }
    }

    public static void main(String[] args) {
        System.out.println(safeDivide(10, 2));  // 5
        System.out.println(safeDivide(10, 0));  // 0
    }
}
```

---

## Spring Boot Connection
- `try-catch` in service methods catches DB errors, external API failures
- `finally` / try-with-resources for closing connections, streams
- Spring's `@Transactional` uses exceptions to decide commit vs rollback
- `RuntimeException` triggers rollback by default in Spring transactions

---

## Key Takeaways
- `try` = risky code, `catch` = handle error, `finally` = always runs
- Multiple catches for different exception types
- try-with-resources auto-closes — prefer it over finally for resources
- Know the hierarchy: `Error` vs `Exception` vs `RuntimeException`

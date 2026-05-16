# Day 24 — Design Pattern: Strategy
**Phase 8 | Time: 30–45 mins**

---

## What is the Strategy Pattern?

**Define a family of algorithms, encapsulate each one, and make them interchangeable.**

The pattern lets you change the algorithm used by an object at runtime without changing the object itself.

Think of it as: **plug in different behaviors via an interface**.

---

## 1. The Problem Without Strategy

```java
class SortingService {
    public void sort(int[] arr, String algorithm) {
        if (algorithm.equals("BUBBLE")) {
            // bubble sort logic
        } else if (algorithm.equals("QUICK")) {
            // quick sort logic
        } else if (algorithm.equals("MERGE")) {
            // merge sort logic
        }
        // Adding a new algorithm = modifying this class → OCP violation
    }
}
```

---

## 2. Strategy Pattern Solution

```java
// Step 1: Define the strategy interface
interface SortStrategy {
    void sort(int[] arr);
}

// Step 2: Create concrete strategies
class BubbleSortStrategy implements SortStrategy {
    @Override
    public void sort(int[] arr) {
        System.out.println("Bubble sort applied");
        // bubble sort implementation
        for (int i = 0; i < arr.length - 1; i++) {
            for (int j = 0; j < arr.length - 1 - i; j++) {
                if (arr[j] > arr[j+1]) {
                    int tmp = arr[j]; arr[j] = arr[j+1]; arr[j+1] = tmp;
                }
            }
        }
    }
}

class QuickSortStrategy implements SortStrategy {
    @Override
    public void sort(int[] arr) {
        System.out.println("Quick sort applied");
        Arrays.sort(arr);  // simplified
    }
}

class InsertionSortStrategy implements SortStrategy {
    @Override
    public void sort(int[] arr) {
        System.out.println("Insertion sort applied");
        for (int i = 1; i < arr.length; i++) {
            int key = arr[i];
            int j = i - 1;
            while (j >= 0 && arr[j] > key) { arr[j+1] = arr[j]; j--; }
            arr[j+1] = key;
        }
    }
}

// Step 3: Context — uses a strategy
class Sorter {
    private SortStrategy strategy;

    public Sorter(SortStrategy strategy) {
        this.strategy = strategy;
    }

    // Can change strategy at runtime
    public void setStrategy(SortStrategy strategy) {
        this.strategy = strategy;
    }

    public void sort(int[] arr) {
        strategy.sort(arr);  // delegates to strategy
    }
}

// Usage
int[] data = {5, 2, 8, 1, 9};

Sorter sorter = new Sorter(new BubbleSortStrategy());
sorter.sort(data);

// Switch strategy at runtime — no code change needed
sorter.setStrategy(new QuickSortStrategy());
sorter.sort(data);

// Adding Merge sort? Create MergeSortStrategy — no changes to Sorter!
```

---

## 3. Real-World: Discount Strategy

```java
interface DiscountStrategy {
    double calculate(double price, int quantity);
}

class NoDiscount implements DiscountStrategy {
    public double calculate(double price, int quantity) {
        return price * quantity;
    }
}

class BulkDiscount implements DiscountStrategy {
    private int minQuantity;
    private double discountPercent;

    BulkDiscount(int minQuantity, double discountPercent) {
        this.minQuantity = minQuantity;
        this.discountPercent = discountPercent;
    }

    public double calculate(double price, int quantity) {
        if (quantity >= minQuantity) {
            return price * quantity * (1 - discountPercent / 100);
        }
        return price * quantity;
    }
}

class SeasonalDiscount implements DiscountStrategy {
    private double rate;
    SeasonalDiscount(double rate) { this.rate = rate; }

    public double calculate(double price, int quantity) {
        return price * quantity * (1 - rate);
    }
}

class MemberDiscount implements DiscountStrategy {
    public double calculate(double price, int quantity) {
        return price * quantity * 0.85;  // 15% off for members
    }
}

// Cart uses whatever discount strategy is configured
class ShoppingCart {
    private DiscountStrategy discountStrategy = new NoDiscount();
    private List<Item> items = new ArrayList<>();

    public void setDiscountStrategy(DiscountStrategy strategy) {
        this.discountStrategy = strategy;
    }

    public double total() {
        return items.stream()
            .mapToDouble(item -> discountStrategy.calculate(item.getPrice(), item.getQuantity()))
            .sum();
    }
}

// Black Friday
ShoppingCart cart = new ShoppingCart();
cart.setDiscountStrategy(new SeasonalDiscount(0.30));  // 30% off

// Member shopping
cart.setDiscountStrategy(new MemberDiscount());

// Bulk order
cart.setDiscountStrategy(new BulkDiscount(10, 20.0));
```

---

## 4. Strategy with Lambda (Java 8+)

Since `SortStrategy` is a functional interface (one method), you can use lambdas instead of concrete classes:

```java
// No need to create BubbleSortStrategy class — just use a lambda
Sorter sorter = new Sorter(arr -> Arrays.sort(arr));

// For complex strategies, still use classes. For simple ones, lambdas are cleaner.
DiscountStrategy tenPercent = (price, qty) -> price * qty * 0.90;
DiscountStrategy noDiscount  = (price, qty) -> price * qty;

ShoppingCart cart = new ShoppingCart();
cart.setDiscountStrategy(tenPercent);
```

---

## 5. Strategy in Spring Boot

Spring Security uses the strategy pattern for password encoding, authentication, authorization:

```java
// PasswordEncoder is a Strategy interface
interface PasswordEncoder {
    String encode(String rawPassword);
    boolean matches(String raw, String encoded);
}

// Concrete strategies
BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();
Pbkdf2PasswordEncoder pbkdf2 = new Pbkdf2PasswordEncoder();

@Bean
public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();  // inject chosen strategy
}

@Service
class AuthService {
    private final PasswordEncoder encoder;  // depends on abstraction

    AuthService(PasswordEncoder encoder) { this.encoder = encoder; }

    public void register(String password) {
        String hashed = encoder.encode(password);  // strategy does the work
        // save hashed to DB
    }
}
```

Other Spring Boot strategy examples:
- `HandlerMapping` — different URL-to-handler strategies
- `HttpMessageConverter` — different serialization strategies
- `TransactionManager` — different transaction strategies

---

## Today's Practice (10 mins)

Implement a `TextFormatter` with strategies for:
1. `UpperCaseFormatter` — converts text to upper case
2. `TitleCaseFormatter` — capitalizes first letter of each word
3. `ReverseFormatter` — reverses the text

```java
interface TextFormatter {
    String format(String text);
}

class UpperCaseFormatter implements TextFormatter {
    public String format(String text) { return text.toUpperCase(); }
}

class TitleCaseFormatter implements TextFormatter {
    public String format(String text) {
        return Arrays.stream(text.split("\\s+"))
            .map(w -> Character.toUpperCase(w.charAt(0)) + w.substring(1).toLowerCase())
            .collect(Collectors.joining(" "));
    }
}

class ReverseFormatter implements TextFormatter {
    public String format(String text) { return new StringBuilder(text).reverse().toString(); }
}

class TextEditor {
    private TextFormatter formatter;

    TextEditor(TextFormatter formatter) { this.formatter = formatter; }
    void setFormatter(TextFormatter f)  { this.formatter = f; }
    String format(String text)          { return formatter.format(text); }
}

// Test
TextEditor editor = new TextEditor(new UpperCaseFormatter());
System.out.println(editor.format("hello world"));  // HELLO WORLD

editor.setFormatter(new TitleCaseFormatter());
System.out.println(editor.format("hello world"));  // Hello World

editor.setFormatter(new ReverseFormatter());
System.out.println(editor.format("hello world"));  // dlrow olleh
```

---

## Key Takeaways
- Strategy = family of algorithms behind a common interface; swap at runtime
- Context holds a reference to a Strategy interface — delegates behavior
- Open/Closed: add strategies by adding classes, not modifying context
- Lambda expressions replace simple strategy classes in Java 8+
- Spring uses Strategy for PasswordEncoder, MessageConverter, HandlerMapping, and more

# Day 28 — Serialization
**Phase 9 | Time: 30–45 mins**

---

## What is Serialization?

**Serialization** = converting a Java object → byte stream (for storage or transmission).  
**Deserialization** = byte stream → Java object.

```
Java Object  →  [serialize]  →  bytes (file / network / cache)
bytes        →  [deserialize] →  Java Object
```

Use cases:
- Saving object state to a file
- Sending objects over a network
- HTTP session storage
- Caching (Redis stores serialized objects)

---

## 1. Making a Class Serializable

Implement the `java.io.Serializable` marker interface (no methods to implement):

```java
import java.io.Serializable;

public class User implements Serializable {
    private static final long serialVersionUID = 1L;  // version control — important!

    private String name;
    private String email;
    private int age;

    public User(String name, String email, int age) {
        this.name  = name;
        this.email = email;
        this.age   = age;
    }

    // getters, toString...
}
```

**`serialVersionUID`** — used during deserialization to verify that the class hasn't changed incompatibly. Always declare it explicitly.

```java
// If you don't declare it, Java generates one from class structure
// Adding a field without updating serialVersionUID → InvalidClassException on deserialization
```

---

## 2. Serializing to a File

```java
import java.io.*;

public class SerializationDemo {
    public static void serialize(Object obj, String filePath) throws IOException {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(filePath))) {
            oos.writeObject(obj);
            System.out.println("Object serialized to: " + filePath);
        }
    }

    public static Object deserialize(String filePath) throws IOException, ClassNotFoundException {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(filePath))) {
            return ois.readObject();
        }
    }

    public static void main(String[] args) throws Exception {
        User user = new User("Alice", "alice@email.com", 30);

        // Serialize
        serialize(user, "user.ser");

        // Deserialize
        User restored = (User) deserialize("user.ser");
        System.out.println(restored.getName());   // Alice
        System.out.println(restored.getEmail());  // alice@email.com
        System.out.println(restored.getAge());    // 30
    }
}
```

---

## 3. transient Keyword

`transient` marks a field to be **excluded from serialization**. Use for:
- Sensitive data (passwords, credit card numbers)
- Fields that don't make sense after deserialization (DB connections, sockets)
- Computed fields that can be recalculated

```java
public class User implements Serializable {
    private static final long serialVersionUID = 1L;

    private String name;
    private String email;
    private transient String password;    // NOT serialized — security
    private transient int cachedHashCode; // NOT serialized — can be recomputed
    private transient Connection dbConn;  // NOT serialized — connection not valid after restore

    // After deserialization:
    // password    = null
    // cachedHashCode = 0
    // dbConn      = null
}
```

---

## 4. Serializing Collections

```java
import java.util.*;

// Lists, Maps implement Serializable — works automatically
List<User> users = Arrays.asList(
    new User("Alice", "alice@email.com", 30),
    new User("Bob",   "bob@email.com",   25)
);

// Serialize entire list
try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream("users.ser"))) {
    oos.writeObject(users);
}

// Deserialize
try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream("users.ser"))) {
    List<User> restored = (List<User>) ois.readObject();
    restored.forEach(u -> System.out.println(u.getName()));
}
```

---

## 5. Custom Serialization

Override `writeObject` and `readObject` to control the process:

```java
public class SecureUser implements Serializable {
    private static final long serialVersionUID = 1L;
    private String name;
    private transient String password;  // will handle manually

    private void writeObject(ObjectOutputStream oos) throws IOException {
        oos.defaultWriteObject();  // write all non-transient fields first
        // Encrypt password before serializing
        String encrypted = encrypt(password);
        oos.writeObject(encrypted);
    }

    private void readObject(ObjectInputStream ois) throws IOException, ClassNotFoundException {
        ois.defaultReadObject();  // read all non-transient fields
        String encrypted = (String) ois.readObject();
        this.password = decrypt(encrypted);  // decrypt on restore
    }

    private String encrypt(String s) { return "ENC:" + s; }  // simplified
    private String decrypt(String s) { return s.replace("ENC:", ""); }
}
```

---

## 6. Externalizable — Full Control

Implement `Externalizable` for complete custom control (must implement `readExternal` and `writeExternal`):

```java
public class Config implements Externalizable {
    private String host;
    private int port;

    // Required: no-arg constructor for Externalizable
    public Config() { }

    public Config(String host, int port) {
        this.host = host;
        this.port = port;
    }

    @Override
    public void writeExternal(ObjectOutput out) throws IOException {
        out.writeUTF(host);
        out.writeInt(port);
    }

    @Override
    public void readExternal(ObjectInput in) throws IOException {
        host = in.readUTF();
        port = in.readInt();
    }
}
```

---

## 7. JSON Serialization — What Spring Boot Uses

Java's built-in serialization is rarely used in modern Spring Boot.
Instead, **Jackson** serializes objects to/from JSON:

```java
import com.fasterxml.jackson.databind.ObjectMapper;

ObjectMapper mapper = new ObjectMapper();

// Object → JSON string
User user = new User("Alice", "alice@email.com", 30);
String json = mapper.writeValueAsString(user);
System.out.println(json);  // {"name":"Alice","email":"alice@email.com","age":30}

// JSON string → Object
User restored = mapper.readValue(json, User.class);
System.out.println(restored.getName());  // Alice
```

```java
// Jackson annotations control serialization
public class UserDTO {
    @JsonProperty("full_name")      // rename field in JSON
    private String name;

    @JsonIgnore                     // exclude from JSON
    private String password;

    @JsonFormat(pattern = "dd/MM/yyyy")  // format date
    private LocalDate birthDate;

    @JsonInclude(JsonInclude.Include.NON_NULL)  // omit if null
    private String phone;
}
```

**Spring Boot auto-configures Jackson** — every `@RestController` method return value is automatically JSON-serialized.

---

## 8. Redis Serialization

Spring Data Redis serializes objects to/from Redis:

```java
@Configuration
public class RedisConfig {
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);
        // Use JSON serialization for readable stored values
        template.setValueSerializer(new GenericJackson2JsonRedisSerializer());
        return template;
    }
}
```

---

## Today's Practice (10 mins)

```java
import java.io.*;
import java.util.*;

class Product implements Serializable {
    private static final long serialVersionUID = 1L;
    private String name;
    private double price;
    private transient int viewCount;  // don't persist

    Product(String name, double price) {
        this.name = name;
        this.price = price;
        this.viewCount = 100;  // simulated
    }

    @Override
    public String toString() {
        return name + " $" + price + " (views: " + viewCount + ")";
    }
}

public class Practice {
    public static void main(String[] args) throws Exception {
        List<Product> products = Arrays.asList(
            new Product("Laptop", 999.99),
            new Product("Phone",  499.99),
            new Product("Tablet", 299.99)
        );

        // Serialize
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream("products.ser"))) {
            oos.writeObject(products);
        }

        // Deserialize
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream("products.ser"))) {
            List<Product> restored = (List<Product>) ois.readObject();
            restored.forEach(System.out::println);
            // viewCount will be 0 — transient fields are not restored
        }
    }
}
```

---

## Key Takeaways
- `Serializable` = marker interface; tells JVM this object can be converted to bytes
- `serialVersionUID` = class version; must match between serialize/deserialize
- `transient` = skip this field during serialization (passwords, connections, caches)
- `ObjectOutputStream` + `writeObject` to serialize; `ObjectInputStream` + `readObject` to deserialize
- Modern Spring Boot uses Jackson JSON serialization, not Java's built-in binary serialization
- Redis, HTTP sessions, distributed caches all depend on serialization

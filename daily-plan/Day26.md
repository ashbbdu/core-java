# Day 26 — Date & Time API (Java 8+)
**Phase 9 | Time: 30–45 mins**

---

## Why the New API?

The old `java.util.Date` and `Calendar` classes were:
- Mutable (not thread-safe)
- Confusing (months 0-indexed, year = year - 1900)
- No timezone support

Java 8 introduced `java.time` — immutable, thread-safe, intuitive.

---

## 1. LocalDate — Date Without Time

```java
import java.time.LocalDate;
import java.time.Month;

// Current date
LocalDate today = LocalDate.now();
System.out.println(today);  // 2026-05-16

// Specific date
LocalDate birthday   = LocalDate.of(1995, 6, 15);
LocalDate birthdate2 = LocalDate.of(1995, Month.JUNE, 15);

// Parse from string
LocalDate parsed = LocalDate.parse("2024-01-25");

// Access fields
System.out.println(today.getYear());        // 2026
System.out.println(today.getMonth());       // MAY
System.out.println(today.getMonthValue());  // 5
System.out.println(today.getDayOfMonth());  // 16
System.out.println(today.getDayOfWeek());   // FRIDAY
System.out.println(today.getDayOfYear());   // 136
```

### Date Arithmetic

```java
LocalDate today = LocalDate.now();

// Adding/subtracting
LocalDate nextWeek   = today.plusDays(7);
LocalDate lastMonth  = today.minusMonths(1);
LocalDate nextYear   = today.plusYears(1);

// Comparison
LocalDate date1 = LocalDate.of(2024, 1, 1);
LocalDate date2 = LocalDate.of(2024, 6, 1);

System.out.println(date1.isBefore(date2));  // true
System.out.println(date1.isAfter(date2));   // false
System.out.println(date1.isEqual(date2));   // false

// Days between two dates
import java.time.temporal.ChronoUnit;
long daysBetween = ChronoUnit.DAYS.between(date1, date2);
System.out.println(daysBetween);  // 152
```

---

## 2. LocalTime — Time Without Date

```java
import java.time.LocalTime;

LocalTime now   = LocalTime.now();
LocalTime noon  = LocalTime.of(12, 0, 0);      // 12:00:00
LocalTime alarm = LocalTime.of(6, 30, 15);     // 06:30:15
LocalTime parsed = LocalTime.parse("14:30:00");

System.out.println(now.getHour());    // 14
System.out.println(now.getMinute());  // 35
System.out.println(now.getSecond());  // 42

// Arithmetic
LocalTime later    = alarm.plusHours(2);    // 08:30:15
LocalTime earlier  = alarm.minusMinutes(30); // 06:00:15
```

---

## 3. LocalDateTime — Date + Time

```java
import java.time.LocalDateTime;

LocalDateTime now = LocalDateTime.now();
System.out.println(now);  // 2026-05-16T14:35:42.123

// Create
LocalDateTime dt = LocalDateTime.of(2024, 6, 15, 10, 30, 0);
// or combine date + time
LocalDateTime combined = LocalDate.of(2024, 6, 15).atTime(LocalTime.of(10, 30));

// Parse
LocalDateTime parsed = LocalDateTime.parse("2024-06-15T10:30:00");

// Used heavily in Spring Boot JPA entities
```

---

## 4. ZonedDateTime — With Timezone

```java
import java.time.ZonedDateTime;
import java.time.ZoneId;

ZonedDateTime utcNow  = ZonedDateTime.now(ZoneId.of("UTC"));
ZonedDateTime istNow  = ZonedDateTime.now(ZoneId.of("Asia/Kolkata"));
ZonedDateTime nyNow   = ZonedDateTime.now(ZoneId.of("America/New_York"));

System.out.println(utcNow);  // 2026-05-16T09:05:42Z[UTC]
System.out.println(istNow);  // 2026-05-16T14:35:42+05:30[Asia/Kolkata]

// Convert between zones
ZonedDateTime istTime = ZonedDateTime.now(ZoneId.of("Asia/Kolkata"));
ZonedDateTime utcTime = istTime.withZoneSameInstant(ZoneId.of("UTC"));
System.out.println("IST: " + istTime);
System.out.println("UTC: " + utcTime);

// Available zone IDs
ZoneId.getAvailableZoneIds().stream()
    .filter(z -> z.contains("India"))
    .forEach(System.out::println);
```

---

## 5. DateTimeFormatter — Format & Parse

```java
import java.time.format.DateTimeFormatter;

LocalDateTime now = LocalDateTime.now();

// Built-in formatters
System.out.println(now.format(DateTimeFormatter.ISO_DATE_TIME));  // 2026-05-16T14:35:42

// Custom format
DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
System.out.println(now.format(fmt));  // 16/05/2026 14:35

DateTimeFormatter dateOnly = DateTimeFormatter.ofPattern("MMMM dd, yyyy");
System.out.println(LocalDate.now().format(dateOnly));  // May 16, 2026

// Parse using custom format
LocalDateTime parsed = LocalDateTime.parse("16/05/2026 14:35",
    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
```

---

## 6. Period and Duration

```java
import java.time.Period;
import java.time.Duration;

// Period — date-based difference (years, months, days)
LocalDate birthdate = LocalDate.of(1995, 6, 15);
LocalDate today     = LocalDate.now();
Period age = Period.between(birthdate, today);
System.out.println("Age: " + age.getYears() + " years, " +
                            age.getMonths() + " months, " +
                            age.getDays() + " days");

// Duration — time-based difference (hours, minutes, seconds, nanos)
LocalTime start = LocalTime.of(9, 0);
LocalTime end   = LocalTime.of(17, 30);
Duration shift = Duration.between(start, end);
System.out.println("Shift: " + shift.toHours() + " hours, " + (shift.toMinutes() % 60) + " minutes");
// 8 hours, 30 minutes
```

---

## 7. Instant — Machine Timestamp

```java
import java.time.Instant;

Instant now = Instant.now();
System.out.println(now);           // 2026-05-16T09:05:42.123Z (UTC epoch)
System.out.println(now.toEpochMilli()); // milliseconds since 1970-01-01

// Convert to LocalDateTime
LocalDateTime local = LocalDateTime.ofInstant(now, ZoneId.of("Asia/Kolkata"));
```

---

## 8. Spring Boot + Date/Time

```java
// JPA entity — use LocalDateTime for DB timestamps
@Entity
public class Order {
    @Id
    private Long id;

    @CreatedDate
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;

    private LocalDate deliveryDate;
}

// Jackson serialization — configure format in application.properties
// spring.jackson.date-format=yyyy-MM-dd HH:mm:ss
// spring.jackson.serialization.write-dates-as-timestamps=false

// DTO with formatted date
public class OrderDTO {
    @JsonFormat(pattern = "dd/MM/yyyy")
    private LocalDate deliveryDate;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}

// Request parameter parsing
@GetMapping("/orders")
public List<Order> getOrders(
    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
    return orderService.findBetween(from, to);
}
```

---

## Today's Practice (10 mins)

```java
public class DateTimePractice {
    public static void main(String[] args) {
        // 1. How many days until next New Year?
        LocalDate today    = LocalDate.now();
        LocalDate newYear  = LocalDate.of(today.getYear() + 1, 1, 1);
        long days = ChronoUnit.DAYS.between(today, newYear);
        System.out.println("Days until New Year: " + days);

        // 2. Format today's date as "16 May 2026"
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("d MMMM yyyy");
        System.out.println(today.format(fmt));

        // 3. What was the date 100 days ago?
        System.out.println("100 days ago: " + today.minusDays(100));

        // 4. Current time in IST and UTC
        ZonedDateTime ist = ZonedDateTime.now(ZoneId.of("Asia/Kolkata"));
        ZonedDateTime utc = ist.withZoneSameInstant(ZoneId.of("UTC"));
        System.out.println("IST: " + ist.format(DateTimeFormatter.ofPattern("HH:mm z")));
        System.out.println("UTC: " + utc.format(DateTimeFormatter.ofPattern("HH:mm z")));
    }
}
```

---

## Key Takeaways
- `LocalDate` — date only; `LocalTime` — time only; `LocalDateTime` — both; `ZonedDateTime` — with timezone
- All are **immutable** — methods return new objects
- `DateTimeFormatter` for formatting and parsing custom patterns
- `Period` — date-based gap; `Duration` — time-based gap; `ChronoUnit.DAYS.between()` for simple day counts
- Use `@JsonFormat` in DTOs, `@DateTimeFormat` on request params, `@CreatedDate` in JPA entities

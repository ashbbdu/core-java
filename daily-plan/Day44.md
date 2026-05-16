# Day 44 — Mini Project: Library Management System
**Capstone Day | Time: 30–45 mins**

---

## Today's Goal

Build a mini Library Management System using EVERYTHING you've learned. This project demonstrates all the Java Core concepts working together.

---

## Concepts Used

- Custom exceptions (Days 1–3)
- Functional interfaces + Lambdas (Days 4–6)
- Day7 (Days 7–11)
- Optional (Day 12)
- Generics (Day 34)
- Collections (Day 35)
- SOLID principles (Days 19–21)
- Design patterns: Builder, Strategy, Observer (Days 22–25)
- Date/Time API (Day 26)
- Multithreading basics (Days 13–16)

---

## Domain

```java
import java.time.*;
import java.util.*;
import java.util.stream.*;
import java.util.concurrent.*;
import java.util.function.*;
import java.util.concurrent.atomic.*;

// --- Enums ---
enum Genre { FICTION, NON_FICTION, SCIENCE, HISTORY, TECHNOLOGY, BIOGRAPHY }
enum BookStatus { AVAILABLE, BORROWED, RESERVED }

// --- Entities ---
class Book {
    private final String isbn;
    private final String title;
    private final String author;
    private final Genre genre;
    private final int year;
    private BookStatus status;

    // Builder
    private Book(Builder b) {
        this.isbn = b.isbn; this.title = b.title; this.author = b.author;
        this.genre = b.genre; this.year = b.year; this.status = BookStatus.AVAILABLE;
    }

    public String getIsbn()     { return isbn; }
    public String getTitle()    { return title; }
    public String getAuthor()   { return author; }
    public Genre getGenre()     { return genre; }
    public int getYear()        { return year; }
    public BookStatus getStatus() { return status; }
    public void setStatus(BookStatus s) { this.status = s; }

    @Override
    public String toString() {
        return String.format("[%s] \"%s\" by %s (%d) — %s", isbn, title, author, year, status);
    }

    public static class Builder {
        private String isbn, title, author;
        private Genre genre;
        private int year;

        public Builder isbn(String v)   { isbn = v;   return this; }
        public Builder title(String v)  { title = v;  return this; }
        public Builder author(String v) { author = v; return this; }
        public Builder genre(Genre v)   { genre = v;  return this; }
        public Builder year(int v)      { year = v;   return this; }
        public Book build() {
            Objects.requireNonNull(isbn,   "isbn required");
            Objects.requireNonNull(title,  "title required");
            Objects.requireNonNull(author, "author required");
            return new Book(this);
        }
    }
}

class Member {
    private final String memberId;
    private final String name;
    private final String email;
    private final LocalDate memberSince;

    Member(String memberId, String name, String email) {
        this.memberId = memberId; this.name = name; this.email = email;
        this.memberSince = LocalDate.now();
    }

    public String getMemberId() { return memberId; }
    public String getName()     { return name; }
    public String getEmail()    { return email; }
    public LocalDate getMemberSince() { return memberSince; }
}

class BorrowRecord {
    private final String isbn;
    private final String memberId;
    private final LocalDate borrowDate;
    private LocalDate returnDate;
    private LocalDate dueDate;

    BorrowRecord(String isbn, String memberId) {
        this.isbn = isbn; this.memberId = memberId;
        this.borrowDate = LocalDate.now();
        this.dueDate = LocalDate.now().plusDays(14);  // 2 week loan
    }

    public String getIsbn()       { return isbn; }
    public String getMemberId()   { return memberId; }
    public LocalDate getBorrowDate() { return borrowDate; }
    public LocalDate getDueDate()    { return dueDate; }
    public LocalDate getReturnDate() { return returnDate; }
    public boolean isOverdue()    { return returnDate == null && LocalDate.now().isAfter(dueDate); }
    public boolean isReturned()   { return returnDate != null; }

    public void markReturned() { this.returnDate = LocalDate.now(); }
}
```

---

## Exceptions

```java
class LibraryException extends RuntimeException {
    LibraryException(String msg) { super(msg); }
}
class BookNotFoundException    extends LibraryException {
    BookNotFoundException(String isbn) { super("Book not found: " + isbn); }
}
class MemberNotFoundException  extends LibraryException {
    MemberNotFoundException(String id) { super("Member not found: " + id); }
}
class BookNotAvailableException extends LibraryException {
    BookNotAvailableException(String isbn) { super("Book not available: " + isbn); }
}
class BookNotBorrowedException  extends LibraryException {
    BookNotBorrowedException(String isbn, String memberId) {
        super("Book " + isbn + " is not borrowed by " + memberId);
    }
}
```

---

## Observer: Event System

```java
enum LibraryEvent { BOOK_BORROWED, BOOK_RETURNED, BOOK_OVERDUE }

interface LibraryListener {
    void onEvent(LibraryEvent event, String bookIsbn, String memberId);
}

class NotificationListener implements LibraryListener {
    public void onEvent(LibraryEvent event, String isbn, String memberId) {
        System.out.printf("[NOTIFY] %s — Book: %s, Member: %s%n", event, isbn, memberId);
    }
}

class AuditListener implements LibraryListener {
    private final List<String> log = new ArrayList<>();
    public void onEvent(LibraryEvent event, String isbn, String memberId) {
        String entry = LocalDateTime.now() + " | " + event + " | " + isbn + " | " + memberId;
        log.add(entry);
    }
    public List<String> getLog() { return Collections.unmodifiableList(log); }
}
```

---

## Strategy: Search Strategy

```java
interface SearchStrategy {
    List<Book> search(Collection<Book> books, String query);
}

class TitleSearch implements SearchStrategy {
    public List<Book> search(Collection<Book> books, String q) {
        return books.stream()
            .filter(b -> b.getTitle().toLowerCase().contains(q.toLowerCase()))
            .collect(Collectors.toList());
    }
}

class AuthorSearch implements SearchStrategy {
    public List<Book> search(Collection<Book> books, String q) {
        return books.stream()
            .filter(b -> b.getAuthor().toLowerCase().contains(q.toLowerCase()))
            .collect(Collectors.toList());
    }
}

class GenreSearch implements SearchStrategy {
    public List<Book> search(Collection<Book> books, String q) {
        try {
            Genre genre = Genre.valueOf(q.toUpperCase());
            return books.stream()
                .filter(b -> b.getGenre() == genre)
                .collect(Collectors.toList());
        } catch (IllegalArgumentException e) {
            return Collections.emptyList();
        }
    }
}
```

---

## Library Service

```java
class LibraryService {
    private final Map<String, Book>         books   = new HashMap<>();
    private final Map<String, Member>       members = new HashMap<>();
    private final List<BorrowRecord>        records = new ArrayList<>();
    private final List<LibraryListener>     listeners = new ArrayList<>();
    private final AtomicLong totalBorrows = new AtomicLong(0);

    private SearchStrategy searchStrategy = new TitleSearch();  // default strategy

    // Observer
    public void addListener(LibraryListener l) { listeners.add(l); }

    private void emit(LibraryEvent event, String isbn, String memberId) {
        listeners.forEach(l -> l.onEvent(event, isbn, memberId));
    }

    // Strategy
    public void setSearchStrategy(SearchStrategy s) { this.searchStrategy = s; }

    // Registration
    public void addBook(Book book)     { books.put(book.getIsbn(), book); }
    public void addMember(Member m)    { members.put(m.getMemberId(), m); }

    // Borrow
    public BorrowRecord borrow(String isbn, String memberId) {
        Book book = Optional.ofNullable(books.get(isbn))
            .orElseThrow(() -> new BookNotFoundException(isbn));
        if (!members.containsKey(memberId))
            throw new MemberNotFoundException(memberId);
        if (book.getStatus() != BookStatus.AVAILABLE)
            throw new BookNotAvailableException(isbn);

        book.setStatus(BookStatus.BORROWED);
        BorrowRecord record = new BorrowRecord(isbn, memberId);
        records.add(record);
        totalBorrows.incrementAndGet();
        emit(LibraryEvent.BOOK_BORROWED, isbn, memberId);
        return record;
    }

    // Return
    public void returnBook(String isbn, String memberId) {
        BorrowRecord record = records.stream()
            .filter(r -> r.getIsbn().equals(isbn) && r.getMemberId().equals(memberId) && !r.isReturned())
            .findFirst()
            .orElseThrow(() -> new BookNotBorrowedException(isbn, memberId));

        record.markReturned();
        books.get(isbn).setStatus(BookStatus.AVAILABLE);
        emit(LibraryEvent.BOOK_RETURNED, isbn, memberId);
    }

    // Search (delegates to strategy)
    public List<Book> search(String query) {
        return searchStrategy.search(books.values(), query);
    }

    // Analytics
    public Map<Genre, Long> booksByGenre() {
        return books.values().stream()
            .collect(Collectors.groupingBy(Book::getGenre, Collectors.counting()));
    }

    public Map<Genre, Long> borrowsByGenre() {
        return records.stream()
            .map(r -> books.get(r.getIsbn()))
            .filter(Objects::nonNull)
            .collect(Collectors.groupingBy(Book::getGenre, Collectors.counting()));
    }

    public List<BorrowRecord> getOverdueRecords() {
        return records.stream()
            .filter(BorrowRecord::isOverdue)
            .collect(Collectors.toList());
    }

    public Optional<Member> getMostActiveMember() {
        return records.stream()
            .collect(Collectors.groupingBy(BorrowRecord::getMemberId, Collectors.counting()))
            .entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(e -> members.get(e.getKey()));
    }

    public long getTotalBorrows() { return totalBorrows.get(); }
}
```

---

## Main — Wire and Run

```java
public class LibraryApp {
    public static void main(String[] args) {
        LibraryService library = new LibraryService();

        // Attach observers
        AuditListener audit = new AuditListener();
        library.addListener(new NotificationListener());
        library.addListener(audit);

        // Add books (Builder pattern)
        library.addBook(new Book.Builder().isbn("ISBN001").title("Clean Code").author("Robert Martin").genre(Genre.TECHNOLOGY).year(2008).build());
        library.addBook(new Book.Builder().isbn("ISBN002").title("Effective Java").author("Joshua Bloch").genre(Genre.TECHNOLOGY).year(2018).build());
        library.addBook(new Book.Builder().isbn("ISBN003").title("Sapiens").author("Yuval Harari").genre(Genre.HISTORY).year(2011).build());
        library.addBook(new Book.Builder().isbn("ISBN004").title("The Martian").author("Andy Weir").genre(Genre.FICTION).year(2011).build());

        // Add members
        library.addMember(new Member("M001", "Alice", "alice@email.com"));
        library.addMember(new Member("M002", "Bob",   "bob@email.com"));

        // Borrow
        library.borrow("ISBN001", "M001");
        library.borrow("ISBN003", "M002");
        library.borrow("ISBN002", "M001");

        // Search — title (default strategy)
        System.out.println("\n=== Title Search: 'Java' ===");
        library.search("Java").forEach(System.out::println);

        // Switch strategy to author
        library.setSearchStrategy(new AuthorSearch());
        System.out.println("\n=== Author Search: 'Harari' ===");
        library.search("Harari").forEach(System.out::println);

        // Return
        library.returnBook("ISBN001", "M001");

        // Analytics
        System.out.println("\n=== Stats ===");
        System.out.println("Total borrows: " + library.getTotalBorrows());
        library.booksByGenre().forEach((g, c) -> System.out.println(g + ": " + c));
        library.getMostActiveMember().ifPresent(m -> System.out.println("Most active: " + m.getName()));

        // Exception demo
        System.out.println("\n=== Exception Handling ===");
        try { library.borrow("ISBN001", "M999"); }
        catch (MemberNotFoundException e) { System.out.println("CAUGHT: " + e.getMessage()); }

        try { library.borrow("ISBN003", "M001"); }  // already borrowed
        catch (BookNotAvailableException e) { System.out.println("CAUGHT: " + e.getMessage()); }

        // Audit log
        System.out.println("\n=== Audit Log ===");
        audit.getLog().forEach(System.out::println);
    }
}
```

---

## Key Takeaways
- Builder pattern constructs complex `Book` objects cleanly
- Strategy pattern makes `search()` flexible — swap without changing service
- Observer pattern notifies audit + notification without coupling
- Custom exception hierarchy gives clear error messages
- Day7 power all analytics: groupBy, count, findFirst, flatMap
- Optional wraps nullable lookups safely
- AtomicLong for thread-safe counter in a shared service

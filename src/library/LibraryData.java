package library;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Acts as the in-memory "database" for the whole application (monolith style --
 * one process, one shared data store, no external DB/service dependency).
 */
public class LibraryData {

    // key = email
    private final Map<String, Admin> admins = new LinkedHashMap<>();
    // key = email
    private final Map<String, Borrower> borrowers = new LinkedHashMap<>();
    // key = ISBN
    private final Map<String, Book> books = new LinkedHashMap<>();

    public Map<String, Admin> getAdmins() { return admins; }
    public Map<String, Borrower> getBorrowers() { return borrowers; }
    public Map<String, Book> getBooks() { return books; }

    /** Looks up any user (admin or borrower) by email, or null if not found. */
    public User findUser(String email) {
        if (admins.containsKey(email)) return admins.get(email);
        if (borrowers.containsKey(email)) return borrowers.get(email);
        return null;
    }

    public boolean emailExists(String email) {
        return admins.containsKey(email) || borrowers.containsKey(email);
    }

    /** Seeds the system with a default admin and some sample books/borrowers for demo purposes. */
    public void seed() {
        admins.put("admin@library.com", new Admin("admin@library.com", PasswordUtil.hash("admin123"), "Library Admin"));

        books.put("ISBN001", new Book("ISBN001", "Effective Java", "Joshua Bloch", 4, 850.0));
        books.put("ISBN002", new Book("ISBN002", "Clean Code", "Robert C. Martin", 2, 700.0));
        books.put("ISBN003", new Book("ISBN003", "Design Patterns", "GoF", 1, 950.0));
        books.put("ISBN004", new Book("ISBN004", "The Pragmatic Programmer", "Andrew Hunt", 5, 600.0));
        books.put("ISBN005", new Book("ISBN005", "Introduction to Algorithms", "CLRS", 3, 1200.0));
        books.put("ISBN006", new Book("ISBN006", "Head First Java", "Kathy Sierra", 0, 550.0));

        Borrower b1 = new Borrower("john@student.com", PasswordUtil.hash("john123"), "John Doe");
        Borrower b2 = new Borrower("mary@student.com", PasswordUtil.hash("mary123"), "Mary Smith");
        borrowers.put(b1.getEmail(), b1);
        borrowers.put(b2.getEmail(), b2);
    }
}

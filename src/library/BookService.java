package library;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class BookService {

    private final LibraryData data;

    public BookService(LibraryData data) {
        this.data = data;
    }

    // ---------- Book CRUD ----------

    public String addBook(String isbn, String name, String author, int quantity, double price) {
        if (data.getBooks().containsKey(isbn)) {
            return "ERROR: A book with ISBN " + isbn + " already exists. Use modify instead.";
        }
        if (quantity < 0 || price < 0) {
            return "ERROR: Quantity and price must be non-negative.";
        }
        data.getBooks().put(isbn, new Book(isbn, name, author, quantity, price));
        return "SUCCESS: Book '" + name + "' added with ISBN " + isbn;
    }

    public String modifyBookQuantity(String isbn, int newQuantity) {
        Book book = data.getBooks().get(isbn);
        if (book == null) return "ERROR: No book found with ISBN " + isbn;
        if (newQuantity < 0) return "ERROR: Quantity cannot be negative.";
        book.setTotalQuantity(newQuantity);
        return "SUCCESS: Quantity for '" + book.getName() + "' updated to " + newQuantity;
    }

    public String modifyBookDetails(String isbn, String newName, String newAuthor, Double newPrice) {
        Book book = data.getBooks().get(isbn);
        if (book == null) return "ERROR: No book found with ISBN " + isbn;
        if (newName != null && !newName.trim().isEmpty()) book.setName(newName);
        if (newAuthor != null && !newAuthor.trim().isEmpty()) book.setAuthor(newAuthor);
        if (newPrice != null && newPrice >= 0) book.setPrice(newPrice);
        return "SUCCESS: Book details updated for ISBN " + isbn;
    }

    public String deleteBook(String isbn) {
        Book book = data.getBooks().get(isbn);
        if (book == null) return "ERROR: No book found with ISBN " + isbn;
        if (book.getAvailableQuantity() < book.getTotalQuantity()) {
            return "ERROR: Cannot delete '" + book.getName() + "' -- some copies are currently borrowed.";
        }
        data.getBooks().remove(isbn);
        return "SUCCESS: Book '" + book.getName() + "' deleted.";
    }

    // ---------- Views ----------

    public List<Book> listSortedByName() {
        List<Book> list = new ArrayList<>(data.getBooks().values());
        list.sort(Comparator.comparing(Book::getName, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    public List<Book> listSortedByQuantity() {
        List<Book> list = new ArrayList<>(data.getBooks().values());
        list.sort(Comparator.comparingInt(Book::getAvailableQuantity).reversed());
        return list;
    }

    public List<Book> searchByName(String nameQuery) {
        List<Book> result = new ArrayList<>();
        String q = nameQuery.toLowerCase();
        for (Book b : data.getBooks().values()) {
            if (b.getName().toLowerCase().contains(q)) result.add(b);
        }
        return result;
    }

    public Book searchByIsbn(String isbn) {
        return data.getBooks().get(isbn);
    }

    // ---------- User management ----------

    public String addAdmin(String email, String password, String name) {
        if (data.emailExists(email)) return "ERROR: Email already registered.";
        data.getAdmins().put(email, new Admin(email, PasswordUtil.hash(password), name));
        return "SUCCESS: Admin '" + name + "' added.";
    }

    public String addBorrower(String email, String password, String name) {
        if (data.emailExists(email)) return "ERROR: Email already registered.";
        data.getBorrowers().put(email, new Borrower(email, PasswordUtil.hash(password), name));
        return "SUCCESS: Borrower '" + name + "' added with an initial security deposit of Rs."
                + Borrower.INITIAL_DEPOSIT;
    }

    public String setBorrowerFineLimit(String email, double newLimit) {
        Borrower b = data.getBorrowers().get(email);
        if (b == null) return "ERROR: No borrower found with email " + email;
        if (newLimit < 0) return "ERROR: Fine limit cannot be negative.";
        b.setFineLimit(newLimit);
        return "SUCCESS: Fine limit for " + b.getName() + " set to Rs." + newLimit;
    }
}

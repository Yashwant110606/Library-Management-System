package library;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ReportService {

    private final LibraryData data;
    public static final int LOW_QUANTITY_THRESHOLD = 3;
    public static final int HEAVILY_BORROWED_THRESHOLD = 3;

    public ReportService(LibraryData data) {
        this.data = data;
    }

    // 1. Books with low quantity so they can be refilled
    public List<Book> booksWithLowQuantity() {
        List<Book> result = new ArrayList<>();
        for (Book b : data.getBooks().values()) {
            if (b.getAvailableQuantity() <= LOW_QUANTITY_THRESHOLD) result.add(b);
        }
        result.sort(Comparator.comparingInt(Book::getAvailableQuantity));
        return result;
    }

    // 2. Books never borrowed by any student
    public List<Book> booksNeverBorrowed() {
        List<Book> result = new ArrayList<>();
        for (Book b : data.getBooks().values()) {
            if (b.getBorrowCount() == 0) result.add(b);
        }
        return result;
    }

    // 3. Books heavily borrowed
    public List<Book> heavilyBorrowedBooks() {
        List<Book> result = new ArrayList<>();
        for (Book b : data.getBooks().values()) {
            if (b.getBorrowCount() >= HEAVILY_BORROWED_THRESHOLD) result.add(b);
        }
        result.sort(Comparator.comparingInt(Book::getBorrowCount).reversed());
        return result;
    }

    // 4. Borrowers who have outstanding (not returned) books as on a given date
    public List<String> outstandingBorrowersAsOn(LocalDate asOnDate) {
        List<String> lines = new ArrayList<>();
        for (Borrower b : data.getBorrowers().values()) {
            for (BorrowRecord r : b.getBorrowHistory()) {
                if (r.getStatus() == BorrowRecord.Status.BORROWED && !r.getBorrowDate().isAfter(asOnDate)) {
                    Book book = data.getBooks().get(r.getIsbn());
                    boolean overdue = r.getDueDate().isBefore(asOnDate);
                    lines.add(String.format("%s (%s) | Book: %-25s | Due: %s%s",
                            b.getName(), b.getEmail(),
                            book != null ? book.getName() : r.getIsbn(),
                            r.getDueDate(),
                            overdue ? "  ** OVERDUE **" : ""));
                }
            }
        }
        return lines;
    }

    // 5. Status of a book by ISBN - who has it and when it's expected back
    public String bookStatusByIsbn(String isbn) {
        Book book = data.getBooks().get(isbn);
        if (book == null) return "ERROR: No book found with ISBN " + isbn;
        StringBuilder sb = new StringBuilder();
        sb.append(book).append("\n");
        boolean anyBorrowed = false;
        for (Borrower b : data.getBorrowers().values()) {
            for (BorrowRecord r : b.getBorrowHistory()) {
                if (r.getIsbn().equalsIgnoreCase(isbn) && r.getStatus() == BorrowRecord.Status.BORROWED) {
                    anyBorrowed = true;
                    sb.append(String.format("  -> Borrowed by: %s (%s) | Expected back (in rack) by: %s%s\n",
                            b.getName(), b.getEmail(), r.getDueDate(),
                            r.getExtensionCount() > 0 ? " [extended " + r.getExtensionCount() + "x]" : ""));
                }
            }
        }
        if (!anyBorrowed) sb.append("  -> All copies currently in the rack / none on loan.\n");
        return sb.toString().trim();
    }

    // ---------- Borrower-facing reports ----------

    public List<Fine> borrowerFineHistory(Borrower b) {
        return b.getFineHistory();
    }

    public List<BorrowRecord> borrowerBookHistory(Borrower b) {
        return b.getBorrowHistory();
    }
}

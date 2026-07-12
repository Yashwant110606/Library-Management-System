package library;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BorrowService {

    public static final int LOAN_PERIOD_DAYS = 15;
    public static final int EXTENSION_DAYS = 15;
    public static final int MAX_EXTENSIONS = 2;
    public static final double CARD_LOST_FINE = 10.0;

    public static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final LibraryData data;
    // transient shopping cart per borrower email -> list of ISBNs selected but not yet checked out
    private final Map<String, List<String>> carts = new LinkedHashMap<>();

    public BorrowService(LibraryData data) {
        this.data = data;
    }

    private List<String> cartOf(String email) {
        return carts.computeIfAbsent(email, k -> new ArrayList<>());
    }

    // ---------- Cart management (Module C-a) ----------

    public String addToCart(Borrower borrower, String isbn) {
        Book book = data.getBooks().get(isbn);
        if (book == null) return "ERROR: No book found with ISBN " + isbn;
        if (!book.isAvailable()) return "ERROR: '" + book.getName() + "' has no available copies right now.";
        if (borrower.hasBookCurrently(isbn)) return "ERROR: You already have this book borrowed. (Module C-b)";
        List<String> cart = cartOf(borrower.getEmail());
        if (cart.contains(isbn)) return "ERROR: This book is already in your cart.";
        long totalAfterAdd = borrower.countCurrentlyBorrowed() + cart.size() + 1;
        if (totalAfterAdd > Borrower.MAX_BOOKS_AT_A_TIME) {
            return "ERROR: You can borrow a maximum of " + Borrower.MAX_BOOKS_AT_A_TIME + " books at a time.";
        }
        cart.add(isbn);
        return "SUCCESS: '" + book.getName() + "' added to cart.";
    }

    public String removeFromCart(Borrower borrower, String isbn) {
        List<String> cart = cartOf(borrower.getEmail());
        if (!cart.remove(isbn)) return "ERROR: That book is not in your cart.";
        return "SUCCESS: Removed from cart.";
    }

    public List<Book> viewCart(Borrower borrower) {
        List<Book> result = new ArrayList<>();
        for (String isbn : cartOf(borrower.getEmail())) {
            Book b = data.getBooks().get(isbn);
            if (b != null) result.add(b);
        }
        return result;
    }

    public void clearCart(Borrower borrower) {
        cartOf(borrower.getEmail()).clear();
    }

    // ---------- Checkout (Module C) ----------

    public String checkout(Borrower borrower) {
        List<String> cart = cartOf(borrower.getEmail());
        if (cart.isEmpty()) return "ERROR: Your cart is empty.";
        if (!borrower.meetsMinimumDeposit()) {
            return "ERROR: You must maintain a minimum security deposit of Rs." + Borrower.MIN_DEPOSIT_TO_BORROW
                    + " to borrow books. Current deposit: Rs." + borrower.getSecurityDeposit();
        }
        if (borrower.isBlockedByFineLimit()) {
            return "ERROR: Outstanding fine Rs." + borrower.getOutstandingFine()
                    + " exceeds your allowed fine limit of Rs." + borrower.getFineLimit()
                    + ". Please settle fines before borrowing more books.";
        }
        if (borrower.countCurrentlyBorrowed() + cart.size() > Borrower.MAX_BOOKS_AT_A_TIME) {
            return "ERROR: This checkout would exceed the maximum of " + Borrower.MAX_BOOKS_AT_A_TIME + " books.";
        }
        // Re-validate availability at the moment of checkout (books could have been borrowed by someone else)
        for (String isbn : cart) {
            Book b = data.getBooks().get(isbn);
            if (b == null || !b.isAvailable()) {
                return "ERROR: '" + (b == null ? isbn : b.getName()) + "' is no longer available. Checkout aborted.";
            }
        }
        LocalDate today = LocalDate.now();
        StringBuilder sb = new StringBuilder("SUCCESS: Checked out the following books (due in " + LOAN_PERIOD_DAYS + " days):\n");
        for (String isbn : cart) {
            Book book = data.getBooks().get(isbn);
            book.decrementAvailable();
            book.incrementBorrowCount();
            BorrowRecord record = new BorrowRecord(borrower.getEmail(), isbn, today, today.plusDays(LOAN_PERIOD_DAYS));
            borrower.getBorrowHistory().add(record);
            sb.append("  - ").append(book.getName()).append(" (Due: ").append(record.getDueDate()).append(")\n");
        }
        cart.clear();
        return sb.toString().trim();
    }

    // ---------- Regulations: extend / exchange / lost card / lost book (Module D) ----------

    private BorrowRecord findActiveRecord(Borrower borrower, String isbn) {
        for (BorrowRecord r : borrower.getActiveRecords()) {
            if (r.getIsbn().equalsIgnoreCase(isbn)) return r;
        }
        return null;
    }

    public String extendTenure(Borrower borrower, String isbn) {
        BorrowRecord record = findActiveRecord(borrower, isbn);
        if (record == null) return "ERROR: You have no active loan for ISBN " + isbn;
        if (record.getExtensionCount() >= MAX_EXTENSIONS) {
            return "ERROR: You have already extended this book's tenure the maximum of " + MAX_EXTENSIONS + " times.";
        }
        record.extendDueDate(EXTENSION_DAYS);
        return "SUCCESS: Due date extended to " + record.getDueDate()
                + " (extension " + record.getExtensionCount() + " of " + MAX_EXTENSIONS + ")";
    }

    /** Exchange = return the currently held book (fine applies if overdue) then borrow a different one. */
    public String exchangeBook(Borrower borrower, String oldIsbn, String newIsbn, LocalDate returnDate) {
        if (oldIsbn.equalsIgnoreCase(newIsbn)) return "ERROR: Exchange must be for a different book.";
        Book newBook = data.getBooks().get(newIsbn);
        if (newBook == null) return "ERROR: No book found with ISBN " + newIsbn;
        if (!newBook.isAvailable()) return "ERROR: '" + newBook.getName() + "' has no available copies.";
        if (borrower.hasBookCurrently(newIsbn)) return "ERROR: You already have that book borrowed.";

        String returnResult = returnBook(borrower, oldIsbn, returnDate);
        if (returnResult.startsWith("ERROR")) return returnResult;

        newBook.decrementAvailable();
        newBook.incrementBorrowCount();
        LocalDate today = LocalDate.now();
        BorrowRecord record = new BorrowRecord(borrower.getEmail(), newIsbn, today, today.plusDays(LOAN_PERIOD_DAYS));
        borrower.getBorrowHistory().add(record);
        return returnResult + "\nSUCCESS: Exchanged for '" + newBook.getName() + "' (Due: " + record.getDueDate() + ")";
    }

    public String reportCardLost(Borrower borrower) {
        if (borrower.isMembershipCardLost()) return "INFO: Membership card is already marked lost.";
        borrower.setMembershipCardLost(true);
        Fine fine = new Fine(borrower.getEmail(), CARD_LOST_FINE, "Membership Card Lost", LocalDate.now());
        borrower.addFine(fine);
        return "SUCCESS: Card reported lost. A fine of Rs." + CARD_LOST_FINE + " has been levied.";
    }

    public String markBookLost(Borrower borrower, String isbn) {
        BorrowRecord record = findActiveRecord(borrower, isbn);
        if (record == null) return "ERROR: You have no active loan for ISBN " + isbn;
        Book book = data.getBooks().get(isbn);
        double fineAmount = book != null ? book.getPrice() * 0.5 : 0.0;
        record.markLost(fineAmount);
        if (book != null) book.removeCopyPermanently();
        Fine fine = new Fine(borrower.getEmail(), fineAmount, "Book Lost: " + (book != null ? book.getName() : isbn), LocalDate.now());
        borrower.addFine(fine);
        return "SUCCESS: Book marked as lost. A fine of Rs." + String.format("%.2f", fineAmount) + " (50% of book cost) has been levied.";
    }

    // ---------- Return & fine calculation (Module D) ----------

    /**
     * Fine rule: books returned more than 15 days after borrow date (i.e. after due date)
     * incur Rs.2/day for the first 10 late days; the per-day rate then DOUBLES for every
     * additional block of 10 late days (exponential growth), capped at 80% of the book's price.
     */
    public static double calculateOverdueFine(long daysLate, double bookPrice) {
        if (daysLate <= 0) return 0.0;
        double fine = 0.0;
        long remaining = daysLate;
        double rate = 2.0;
        while (remaining > 0) {
            long block = Math.min(10, remaining);
            fine += block * rate;
            remaining -= 10;
            rate *= 2; // exponential increase every 10-day block
        }
        double cap = 0.8 * bookPrice;
        return Math.min(fine, cap);
    }

    public String returnBook(Borrower borrower, String isbn, LocalDate returnDate) {
        BorrowRecord record = findActiveRecord(borrower, isbn);
        if (record == null) return "ERROR: You have no active loan for ISBN " + isbn;
        Book book = data.getBooks().get(isbn);
        long daysLate = record.getDueDate().isBefore(returnDate)
                ? java.time.temporal.ChronoUnit.DAYS.between(record.getDueDate(), returnDate) : 0;
        double fine = book != null ? calculateOverdueFine(daysLate, book.getPrice()) : 0.0;

        record.markReturned(returnDate, fine, daysLate > 0 ? "Late return by " + daysLate + " day(s)" : null);
        if (book != null) book.incrementAvailable();

        StringBuilder sb = new StringBuilder("SUCCESS: '" + (book != null ? book.getName() : isbn) + "' returned on " + returnDate);
        if (fine > 0) {
            Fine fineObj = new Fine(borrower.getEmail(), fine, "Late return (" + daysLate + " days) of " + (book != null ? book.getName() : isbn), returnDate);
            borrower.addFine(fineObj);
            sb.append("\nA fine of Rs.").append(String.format("%.2f", fine)).append(" has been levied for ").append(daysLate).append(" day(s) delay.");
        } else {
            sb.append(" -- on time, no fine.");
        }
        return sb.toString();
    }

    /** Applies a payment towards a borrower's outstanding fines, either by cash or by deposit deduction. */
    public String payFine(Borrower borrower, double amount, String mode) {
        if (amount <= 0) return "ERROR: Amount must be positive.";
        if (amount > borrower.getOutstandingFine()) {
            return "ERROR: Amount exceeds outstanding fine of Rs." + borrower.getOutstandingFine();
        }
        if ("DEPOSIT".equalsIgnoreCase(mode)) {
            borrower.deductDeposit(amount);
        }
        borrower.settleFine(amount);
        // mark oldest unpaid fines as paid up to the amount (simple FIFO settlement for display purposes)
        double remaining = amount;
        for (Fine f : borrower.getFineHistory()) {
            if (remaining <= 0) break;
            if (!f.isPaid()) {
                f.markPaid(mode.toUpperCase());
                remaining -= f.getAmount();
            }
        }
        return "SUCCESS: Rs." + amount + " paid via " + mode.toUpperCase()
                + ". Remaining outstanding fine: Rs." + borrower.getOutstandingFine();
    }
}

package library;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

public class ConsoleUI {

    private final Scanner sc = new Scanner(System.in);
    private final LibraryData data = new LibraryData();
    private final AuthService authService = new AuthService(data);
    private final BookService bookService = new BookService(data);
    private final BorrowService borrowService = new BorrowService(data);
    private final ReportService reportService = new ReportService(data);

    public void start() {
        data.seed();
        System.out.println("=================================================");
        System.out.println("   WELCOME TO THE LIBRARY MANAGEMENT SYSTEM");
        System.out.println("=================================================");
        System.out.println("(Demo logins -> Admin: admin@library.com / admin123");
        System.out.println("               Borrower: john@student.com / john123)");

        while (true) {
            System.out.println("\n1. Login\n2. Exit");
            String choice = prompt("Choose an option: ");
            if (choice.equals("2")) {
                System.out.println("Goodbye!");
                break;
            } else if (choice.equals("1")) {
                loginFlow();
            } else {
                System.out.println("Invalid option.");
            }
        }
        sc.close();
    }

    // ================= MODULE A: AUTHENTICATION =================

    private void loginFlow() {
        String email = prompt("Email ID: ");
        String password = prompt("Password: ");
        User user = authService.login(email, password);
        if (user == null) {
            System.out.println("Authentication failed. Invalid email/password or inactive account.");
            return;
        }
        System.out.println("\nLogin successful. Welcome, " + user.getName() + " (" + user.getRole() + ")!");
        if (user instanceof Admin) {
            adminMenu((Admin) user);
        } else if (user instanceof Borrower) {
            borrowerMenu((Borrower) user);
        }
    }

    // ================= ADMIN MENU =================

    private void adminMenu(Admin admin) {
        while (true) {
            System.out.println("\n----------- ADMIN MENU (" + admin.getName() + ") -----------");
            System.out.println("1. Add Book");
            System.out.println("2. Modify Book (quantity/details)");
            System.out.println("3. Delete Book");
            System.out.println("4. View All Books (sorted)");
            System.out.println("5. Search Book (name/ISBN)");
            System.out.println("6. Add Admin");
            System.out.println("7. Add Borrower");
            System.out.println("8. Manage Borrower Fine Limit");
            System.out.println("9. Reports");
            System.out.println("0. Logout");
            String choice = prompt("Choose an option: ");
            switch (choice) {
                case "1": adminAddBook(); break;
                case "2": adminModifyBook(); break;
                case "3": adminDeleteBook(); break;
                case "4": adminViewBooks(); break;
                case "5": adminSearchBook(); break;
                case "6": adminAddAdmin(); break;
                case "7": adminAddBorrower(); break;
                case "8": adminManageFineLimit(); break;
                case "9": adminReportsMenu(); break;
                case "0": System.out.println("Logged out."); return;
                default: System.out.println("Invalid option.");
            }
        }
    }

    private void adminAddBook() {
        String isbn = prompt("ISBN: ");
        String name = prompt("Book Name: ");
        String author = prompt("Author: ");
        int qty = promptInt("Quantity: ");
        double price = promptDouble("Price (Rs.): ");
        System.out.println(bookService.addBook(isbn, name, author, qty, price));
    }

    private void adminModifyBook() {
        String isbn = prompt("ISBN of book to modify: ");
        Book book = bookService.searchByIsbn(isbn);
        if (book == null) { System.out.println("ERROR: Book not found."); return; }
        System.out.println("Current: " + book);
        System.out.println("1. Update Available Quantity\n2. Update Name/Author/Price");
        String opt = prompt("Choose: ");
        if (opt.equals("1")) {
            int qty = promptInt("New total quantity: ");
            System.out.println(bookService.modifyBookQuantity(isbn, qty));
        } else if (opt.equals("2")) {
            String name = prompt("New name (blank to keep): ");
            String author = prompt("New author (blank to keep): ");
            String priceStr = prompt("New price (blank to keep): ");
            Double price = priceStr.trim().isEmpty() ? null : Double.parseDouble(priceStr);
            System.out.println(bookService.modifyBookDetails(isbn, name, author, price));
        } else {
            System.out.println("Invalid option.");
        }
    }

    private void adminDeleteBook() {
        String isbn = prompt("ISBN of book to delete: ");
        System.out.println(bookService.deleteBook(isbn));
    }

    private void adminViewBooks() {
        System.out.println("1. Sort by Name\n2. Sort by Available Quantity");
        String opt = prompt("Choose: ");
        List<Book> books = opt.equals("2") ? bookService.listSortedByQuantity() : bookService.listSortedByName();
        printBooks(books);
    }

    private void adminSearchBook() {
        System.out.println("1. Search by Name\n2. Search by ISBN");
        String opt = prompt("Choose: ");
        if (opt.equals("2")) {
            Book b = bookService.searchByIsbn(prompt("ISBN: "));
            System.out.println(b != null ? b : "No book found.");
        } else {
            List<Book> results = bookService.searchByName(prompt("Name keyword: "));
            printBooks(results);
        }
    }

    private void adminAddAdmin() {
        String email = prompt("New Admin Email: ");
        String pass = prompt("Password: ");
        String name = prompt("Name: ");
        System.out.println(bookService.addAdmin(email, pass, name));
    }

    private void adminAddBorrower() {
        String email = prompt("New Borrower Email: ");
        String pass = prompt("Password: ");
        String name = prompt("Name: ");
        System.out.println(bookService.addBorrower(email, pass, name));
    }

    private void adminManageFineLimit() {
        String email = prompt("Borrower Email: ");
        Borrower b = data.getBorrowers().get(email);
        if (b == null) { System.out.println("ERROR: Borrower not found."); return; }
        System.out.println(b.getName() + " -- Current fine limit: Rs." + b.getFineLimit());
        double newLimit = promptDouble("New fine limit (Rs.): ");
        System.out.println(bookService.setBorrowerFineLimit(email, newLimit));
    }

    private void adminReportsMenu() {
        System.out.println("\n--- REPORTS ---");
        System.out.println("1. Books with low quantity");
        System.out.println("2. Books never borrowed");
        System.out.println("3. Heavily borrowed books");
        System.out.println("4. Borrowers with outstanding books as on a date");
        System.out.println("5. Book status by ISBN");
        String opt = prompt("Choose: ");
        switch (opt) {
            case "1": printBooks(reportService.booksWithLowQuantity()); break;
            case "2": printBooks(reportService.booksNeverBorrowed()); break;
            case "3": printBooks(reportService.heavilyBorrowedBooks()); break;
            case "4": {
                LocalDate date = promptDate("As-on date (DD/MM/YYYY): ");
                if (date == null) return;
                List<String> lines = reportService.outstandingBorrowersAsOn(date);
                if (lines.isEmpty()) System.out.println("No outstanding books as on " + date);
                else lines.forEach(System.out::println);
                break;
            }
            case "5": {
                String isbn = prompt("ISBN: ");
                System.out.println(reportService.bookStatusByIsbn(isbn));
                break;
            }
            default: System.out.println("Invalid option.");
        }
    }

    // ================= BORROWER MENU =================

    private void borrowerMenu(Borrower borrower) {
        while (true) {
            System.out.println("\n----------- BORROWER MENU (" + borrower.getName() + ") -----------");
            System.out.println("Deposit: Rs." + borrower.getSecurityDeposit()
                    + " | Outstanding Fine: Rs." + borrower.getOutstandingFine()
                    + " | Books held: " + borrower.countCurrentlyBorrowed() + "/" + Borrower.MAX_BOOKS_AT_A_TIME);
            System.out.println("1. View Available Books");
            System.out.println("2. Search Book (name/ISBN)");
            System.out.println("3. Add Book to Cart");
            System.out.println("4. Remove Book from Cart");
            System.out.println("5. View Cart & Checkout");
            System.out.println("6. My Borrowed Books (Extend / Exchange / Return / Report Lost)");
            System.out.println("7. Report Membership Card Lost");
            System.out.println("8. Pay Fine");
            System.out.println("9. My Reports (Fine History / Borrow History)");
            System.out.println("0. Logout");
            String choice = prompt("Choose an option: ");
            switch (choice) {
                case "1": printBooks(bookService.listSortedByName()); break;
                case "2": adminSearchBook(); break; // reuse same search UI
                case "3": {
                    String isbn = resolveIsbnFromUser();
                    if (isbn != null) System.out.println(borrowService.addToCart(borrower, isbn));
                    break;
                }
                case "4": {
                    String isbn = prompt("ISBN to remove from cart: ");
                    System.out.println(borrowService.removeFromCart(borrower, isbn));
                    break;
                }
                case "5": borrowerViewCartAndCheckout(borrower); break;
                case "6": borrowerActiveBooksMenu(borrower); break;
                case "7": System.out.println(borrowService.reportCardLost(borrower)); break;
                case "8": borrowerPayFine(borrower); break;
                case "9": borrowerReportsMenu(borrower); break;
                case "0": System.out.println("Logged out."); return;
                default: System.out.println("Invalid option.");
            }
        }
    }

    private String resolveIsbnFromUser() {
        System.out.println("Find book by: 1. ISBN  2. Name");
        String opt = prompt("Choose: ");
        if (opt.equals("2")) {
            List<Book> results = bookService.searchByName(prompt("Name keyword: "));
            if (results.isEmpty()) { System.out.println("No matching books."); return null; }
            printBooks(results);
            return prompt("Enter exact ISBN from above: ");
        }
        return prompt("ISBN: ");
    }

    private void borrowerViewCartAndCheckout(Borrower borrower) {
        List<Book> cart = borrowService.viewCart(borrower);
        if (cart.isEmpty()) { System.out.println("Your cart is empty."); return; }
        System.out.println("--- Your Cart ---");
        printBooks(cart);
        String confirm = prompt("Proceed to checkout? (Y/N): ");
        if (confirm.equalsIgnoreCase("Y")) {
            System.out.println(borrowService.checkout(borrower));
        } else {
            System.out.println("Checkout cancelled. Items remain in your cart.");
        }
    }

    private void borrowerActiveBooksMenu(Borrower borrower) {
        List<BorrowRecord> active = borrower.getActiveRecords();
        if (active.isEmpty()) { System.out.println("You have no currently borrowed books."); return; }
        System.out.println("--- Your Active Loans ---");
        for (BorrowRecord r : active) {
            Book b = data.getBooks().get(r.getIsbn());
            System.out.println(r + " | Title: " + (b != null ? b.getName() : "?"));
        }
        String isbn = prompt("Enter ISBN to act on: ");
        boolean found = active.stream().anyMatch(r -> r.getIsbn().equalsIgnoreCase(isbn));
        if (!found) { System.out.println("That ISBN is not among your active loans."); return; }

        System.out.println("1. Extend Tenure\n2. Exchange Book\n3. Return Book\n4. Report Book Lost");
        String opt = prompt("Choose: ");
        switch (opt) {
            case "1": System.out.println(borrowService.extendTenure(borrower, isbn)); break;
            case "2": {
                String newIsbn = resolveIsbnFromUser();
                if (newIsbn == null) return;
                LocalDate returnDate = promptDate("Return date for old book (DD/MM/YYYY): ");
                if (returnDate == null) return;
                System.out.println(borrowService.exchangeBook(borrower, isbn, newIsbn, returnDate));
                break;
            }
            case "3": {
                LocalDate returnDate = promptDate("Return date (DD/MM/YYYY): ");
                if (returnDate == null) return;
                System.out.println(borrowService.returnBook(borrower, isbn, returnDate));
                break;
            }
            case "4": System.out.println(borrowService.markBookLost(borrower, isbn)); break;
            default: System.out.println("Invalid option.");
        }
    }

    private void borrowerPayFine(Borrower borrower) {
        if (borrower.getOutstandingFine() <= 0) { System.out.println("You have no outstanding fine."); return; }
        System.out.println("Outstanding fine: Rs." + borrower.getOutstandingFine());
        double amount = promptDouble("Amount to pay: ");
        System.out.println("1. Cash\n2. Deduct from Security Deposit");
        String opt = prompt("Choose: ");
        String mode = opt.equals("2") ? "DEPOSIT" : "CASH";
        System.out.println(borrowService.payFine(borrower, amount, mode));
    }

    private void borrowerReportsMenu(Borrower borrower) {
        System.out.println("1. Fine History\n2. Borrow History");
        String opt = prompt("Choose: ");
        if (opt.equals("1")) {
            List<Fine> fines = reportService.borrowerFineHistory(borrower);
            if (fines.isEmpty()) System.out.println("No fines on record.");
            else fines.forEach(System.out::println);
        } else if (opt.equals("2")) {
            List<BorrowRecord> history = reportService.borrowerBookHistory(borrower);
            if (history.isEmpty()) System.out.println("No borrow history.");
            else history.forEach(System.out::println);
        } else {
            System.out.println("Invalid option.");
        }
    }

    // ================= HELPERS =================

    private void printBooks(List<Book> books) {
        if (books.isEmpty()) { System.out.println("No books found."); return; }
        books.forEach(System.out::println);
    }

    private String prompt(String label) {
        System.out.print(label);
        return sc.nextLine().trim();
    }

    private int promptInt(String label) {
        while (true) {
            try {
                return Integer.parseInt(prompt(label));
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid whole number.");
            }
        }
    }

    private double promptDouble(String label) {
        while (true) {
            try {
                return Double.parseDouble(prompt(label));
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }

    /** Returns null if user enters blank (used to allow cancelling out). */
    private LocalDate promptDate(String label) {
        while (true) {
            String s = prompt(label);
            if (s.isEmpty()) return null;
            try {
                return LocalDate.parse(s, BorrowService.DATE_FMT);
            } catch (DateTimeParseException e) {
                System.out.println("Please enter date in DD/MM/YYYY format.");
            }
        }
    }
}

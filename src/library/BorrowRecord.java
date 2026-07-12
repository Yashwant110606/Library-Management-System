package library;

import java.time.LocalDate;

public class BorrowRecord {

    public enum Status { BORROWED, RETURNED, LOST }

    private static int counter = 1000;

    private final String recordId;
    private final String borrowerEmail;
    private final String isbn;
    private final LocalDate borrowDate;
    private LocalDate dueDate;
    private LocalDate returnDate;
    private int extensionCount;
    private Status status;
    private double fineAmount;
    private String fineReason;

    public BorrowRecord(String borrowerEmail, String isbn, LocalDate borrowDate, LocalDate dueDate) {
        this.recordId = "TXN" + (counter++);
        this.borrowerEmail = borrowerEmail;
        this.isbn = isbn;
        this.borrowDate = borrowDate;
        this.dueDate = dueDate;
        this.extensionCount = 0;
        this.status = Status.BORROWED;
        this.fineAmount = 0.0;
        this.fineReason = null;
    }

    public String getRecordId() { return recordId; }
    public String getBorrowerEmail() { return borrowerEmail; }
    public String getIsbn() { return isbn; }
    public LocalDate getBorrowDate() { return borrowDate; }
    public LocalDate getDueDate() { return dueDate; }
    public LocalDate getReturnDate() { return returnDate; }
    public int getExtensionCount() { return extensionCount; }
    public Status getStatus() { return status; }
    public double getFineAmount() { return fineAmount; }
    public String getFineReason() { return fineReason; }

    public void extendDueDate(int days) {
        this.dueDate = this.dueDate.plusDays(days);
        this.extensionCount++;
    }

    public void markReturned(LocalDate returnDate, double fine, String fineReason) {
        this.returnDate = returnDate;
        this.status = Status.RETURNED;
        this.fineAmount = fine;
        this.fineReason = fineReason;
    }

    public void markLost(double fine) {
        this.status = Status.LOST;
        this.returnDate = LocalDate.now();
        this.fineAmount = fine;
        this.fineReason = "Book Lost";
    }

    @Override
    public String toString() {
        return String.format("%s | ISBN: %-12s | Borrowed: %s | Due: %s | Status: %s%s",
                recordId, isbn, borrowDate, dueDate, status,
                returnDate != null ? " | Returned: " + returnDate : "");
    }
}

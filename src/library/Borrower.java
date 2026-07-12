package library;

import java.util.ArrayList;
import java.util.List;

public class Borrower extends User {

    public static final double INITIAL_DEPOSIT = 1500.0;
    public static final double MIN_DEPOSIT_TO_BORROW = 500.0;
    public static final int MAX_BOOKS_AT_A_TIME = 3;
    public static final double DEFAULT_FINE_LIMIT = 500.0;

    private double securityDeposit;
    private double fineLimit;          // threshold above which unpaid fine blocks new borrowing
    private double outstandingFine;    // total unpaid fine amount
    private boolean membershipCardLost;
    private final List<BorrowRecord> borrowHistory;   // all records, active + returned + lost
    private final List<Fine> fineHistory;
    private boolean active; // false if account closed

    public Borrower(String email, String passwordHash, String name) {
        super(email, passwordHash, name);
        this.securityDeposit = INITIAL_DEPOSIT;
        this.fineLimit = DEFAULT_FINE_LIMIT;
        this.outstandingFine = 0.0;
        this.membershipCardLost = false;
        this.borrowHistory = new ArrayList<>();
        this.fineHistory = new ArrayList<>();
        this.active = true;
    }

    @Override
    public String getRole() { return "BORROWER"; }

    public double getSecurityDeposit() { return securityDeposit; }
    public double getFineLimit() { return fineLimit; }
    public double getOutstandingFine() { return outstandingFine; }
    public boolean isMembershipCardLost() { return membershipCardLost; }
    public List<BorrowRecord> getBorrowHistory() { return borrowHistory; }
    public List<Fine> getFineHistory() { return fineHistory; }
    public boolean isActive() { return active; }

    public void setFineLimit(double fineLimit) { this.fineLimit = fineLimit; }
    public void setMembershipCardLost(boolean lost) { this.membershipCardLost = lost; }
    public void closeAccount() { this.active = false; }

    public void deductDeposit(double amount) {
        this.securityDeposit -= amount;
    }

    public void refundDeposit(double amount) {
        this.securityDeposit += amount;
    }

    public long countCurrentlyBorrowed() {
        return borrowHistory.stream().filter(r -> r.getStatus() == BorrowRecord.Status.BORROWED).count();
    }

    public boolean hasBookCurrently(String isbn) {
        return borrowHistory.stream().anyMatch(r ->
                r.getStatus() == BorrowRecord.Status.BORROWED && r.getIsbn().equalsIgnoreCase(isbn));
    }

    public List<BorrowRecord> getActiveRecords() {
        List<BorrowRecord> active = new ArrayList<>();
        for (BorrowRecord r : borrowHistory) {
            if (r.getStatus() == BorrowRecord.Status.BORROWED) active.add(r);
        }
        return active;
    }

    public void addFine(Fine fine) {
        fineHistory.add(fine);
        outstandingFine += fine.getAmount();
    }

    /** Reduces outstanding fine when (part of) it is settled. */
    public void settleFine(double amount) {
        outstandingFine = Math.max(0, outstandingFine - amount);
    }

    public boolean canBorrowMoreBooks() {
        return countCurrentlyBorrowed() < MAX_BOOKS_AT_A_TIME;
    }

    public boolean meetsMinimumDeposit() {
        return securityDeposit >= MIN_DEPOSIT_TO_BORROW;
    }

    public boolean isBlockedByFineLimit() {
        return outstandingFine > fineLimit;
    }
}

package library;

import java.time.LocalDate;

/**
 * Represents a single fine event levied against a borrower.
 */
public class Fine {
    private String borrowerEmail;
    private double amount;
    private String reason;
    private LocalDate dateIssued;
    private boolean paid;
    private String paymentMode; // CASH or DEPOSIT

    public Fine(String borrowerEmail, double amount, String reason, LocalDate dateIssued) {
        this.borrowerEmail = borrowerEmail;
        this.amount = amount;
        this.reason = reason;
        this.dateIssued = dateIssued;
        this.paid = false;
        this.paymentMode = null;
    }

    public double getAmount() { return amount; }
    public String getReason() { return reason; }
    public LocalDate getDateIssued() { return dateIssued; }
    public boolean isPaid() { return paid; }
    public String getPaymentMode() { return paymentMode; }

    public void markPaid(String mode) {
        this.paid = true;
        this.paymentMode = mode;
    }

    @Override
    public String toString() {
        return String.format("Date: %s | Amount: Rs.%.2f | Reason: %-30s | Status: %s%s",
                dateIssued, amount, reason,
                paid ? "PAID" : "UNPAID",
                paid ? " (" + paymentMode + ")" : "");
    }
}

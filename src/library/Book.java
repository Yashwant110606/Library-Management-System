package library;

/**
 * Represents a Book in the library inventory.
 */
public class Book {
    private String isbn;
    private String name;
    private String author;
    private int totalQuantity;
    private int availableQuantity;
    private double price;
    private int borrowCount; // total number of times this book has been borrowed (lifetime)

    public Book(String isbn, String name, String author, int totalQuantity, double price) {
        this.isbn = isbn;
        this.name = name;
        this.author = author;
        this.totalQuantity = totalQuantity;
        this.availableQuantity = totalQuantity;
        this.price = price;
        this.borrowCount = 0;
    }

    public String getIsbn() { return isbn; }
    public String getName() { return name; }
    public String getAuthor() { return author; }
    public int getTotalQuantity() { return totalQuantity; }
    public int getAvailableQuantity() { return availableQuantity; }
    public double getPrice() { return price; }
    public int getBorrowCount() { return borrowCount; }

    public void setName(String name) { this.name = name; }
    public void setAuthor(String author) { this.author = author; }
    public void setPrice(double price) { this.price = price; }

    /** Sets the total quantity and adjusts available quantity by the same delta. */
    public void setTotalQuantity(int newTotalQuantity) {
        int delta = newTotalQuantity - this.totalQuantity;
        this.totalQuantity = newTotalQuantity;
        this.availableQuantity = Math.max(0, this.availableQuantity + delta);
    }

    public boolean isAvailable() { return availableQuantity > 0; }

    public void decrementAvailable() { availableQuantity = Math.max(0, availableQuantity - 1); }

    public void incrementAvailable() { availableQuantity = Math.min(totalQuantity, availableQuantity + 1); }

    /** Called when a book is reported lost -- permanently removes one copy from circulation. */
    public void removeCopyPermanently() {
        totalQuantity = Math.max(0, totalQuantity - 1);
        // available quantity was already decremented when the book was borrowed
    }

    public void incrementBorrowCount() { borrowCount++; }

    @Override
    public String toString() {
        return String.format("ISBN: %-15s | %-30s | Author: %-20s | Available: %d/%d | Price: Rs.%.2f",
                isbn, name, author, availableQuantity, totalQuantity, price);
    }
}

# Library Management System (Console, Java)

A monolithic, console-based Library Management System built for interview
preparation (Zoho-style). Everything runs in a single Java process using
in-memory collections as the data store — no external DB required — which
keeps the "monolith" scope honest while still being organized into clean,
layered classes.

## How to compile and run

```bash
cd src
javac -d ../bin library/*.java
cd ..
java -cp bin library.Main
```

## Demo logins (seeded on startup)

| Role     | Email               | Password |
|----------|----------------------|----------|
| Admin    | admin@library.com    | admin123 |
| Borrower | john@student.com     | john123  |
| Borrower | mary@student.com     | mary123  |

## Architecture (layers)

```
Main            -> entry point
ConsoleUI       -> all menus / user I/O (presentation layer)
AuthService     -> Module A: login
BookService     -> Module B: inventory + user management
BorrowService   -> Module C & D: cart, checkout, extend/exchange/lost, fines
ReportService   -> Module E: admin & borrower reports
LibraryData     -> in-memory "database" (Maps), seeded with demo data
Book / User / Admin / Borrower / BorrowRecord / Fine -> domain models
PasswordUtil    -> SHA-256 password hashing (never store/compare plaintext)
```

This separation (UI vs. service vs. data) is intentionally similar to a
layered monolith you'd describe in an interview, even though there's no
network boundary between the layers.

## Module-by-module mapping

**Module A — Authentication**
- `AuthService.login()` looks up the user by email across both Admin and
  Borrower maps, hashes the supplied password and compares hashes.
- `ConsoleUI` shows a role-specific welcome menu after login.

**Module B — Book Inventory Management**
- Add / modify (quantity or details) / delete a book — `BookService`.
- Add other Admins and Borrowers — `BookService.addAdmin/addBorrower`
  (a new Borrower automatically gets the Rs.1500 initial security deposit).
- View books sorted by name or available quantity.
- Search by name (substring, case-insensitive) or exact ISBN.
- Manage a borrower's fine limit (the unpaid-fine threshold above which
  new borrowing is blocked — a realistic control real library systems use).

**Module C — Borrowing Books**
- View all books, search by name/ISBN.
- Add to / remove from a per-borrower shopping cart before checkout.
- Checkout enforces: max 3 books at a time, no duplicate ISBN concurrently
  held, and a minimum Rs.500 security deposit balance.
- Availability is re-validated at checkout time in case someone else grabbed
  the last copy while it sat in your cart (a small real-world race-condition
  nod).

**Module D — Fine and Regulations**
- Each Borrower starts with a Rs.1500 caution deposit (`Borrower.INITIAL_DEPOSIT`).
- Overdue fine: Rs.2/day for the first 10 late days, then the daily rate
  doubles every further 10-day block (exponential growth), capped at 80% of
  the book's price — see `BorrowService.calculateOverdueFine()`.
- Lost book: 50% of the book's price; the copy is permanently removed from
  total stock (it's gone) and one active loan is closed out as `LOST`.
- Lost membership card: flat Rs.10 fine.
- Fines can be settled by cash or by deduction from the security deposit
  (`BorrowService.payFine`).
- A book's tenure can be extended a maximum of 2 times, 15 days each time.
- All 3 concurrently-borrowed books must have distinct ISBNs (enforced on
  cart-add and at checkout).
- Per active loan a borrower can: extend tenure, exchange for a different
  book, report the membership card lost, or mark the book itself as lost.
- Return date is captured from the user in `DD/MM/YYYY` format.

**Module E — Reports**

Admin:
1. Books with low available quantity (`ReportService.booksWithLowQuantity`).
2. Books never borrowed by anyone (`booksNeverBorrowed`).
3. Heavily borrowed books, sorted by lifetime borrow count (`heavilyBorrowedBooks`).
4. Borrowers with outstanding (unreturned) books as on a given date,
   flagging overdue ones (`outstandingBorrowersAsOn`).
5. Status of a book by ISBN — who holds it and the expected return date
   (`bookStatusByIsbn`).

Borrower (self-service):
1. Personal fine history with reasons (`borrowerFineHistory`).
2. Personal borrow history, including returned/lost books (`borrowerBookHistory`).

## Design choices worth mentioning in an interview

- **Layering** keeps I/O (`ConsoleUI`) separate from business rules
  (`*Service` classes) and data (`LibraryData`), so the same services could
  later sit behind a REST controller with no change to their logic.
- **Domain invariants live on the model**, e.g. `Borrower.canBorrowMoreBooks()`,
  `Borrower.meetsMinimumDeposit()`, `Book.isAvailable()` — services orchestrate,
  models protect their own rules.
- **Passwords are hashed** (SHA-256) rather than stored/compared in plaintext.
- **Cart is transient, per-session state**, separate from the persisted
  `BorrowRecord` history, mirroring how a real e-commerce-style checkout
  would be modeled.
- **Extensible for persistence**: swapping `LibraryData`'s in-memory `Map`s
  for JDBC/JPA repositories would require no changes to `ConsoleUI` or the
  service classes' public APIs — a natural "what would you change to make
  this production-ready?" talking point.

## Possible follow-up enhancements to mention if asked

- Persist data to a file or real database (JDBC/H2) between runs.
- Multi-threading / concurrent borrowing safety (currently single-threaded).
- Email/SMS due-date reminders.
- Waitlist/reservation queue for books with zero availability.
- Pagination for large catalogs.

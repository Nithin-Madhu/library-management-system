# Library Management System

A Java 17 console application for managing a library catalog, patrons, multiple branches, and lending. Data is held in memory and resets when the program exits; no database or external service is required.

## Run

With Maven installed:

```sh
mvn package
java -cp target/classes com.example.library.app.LibraryApp
```

Or compile from PowerShell with a JDK 17 or later:

```powershell
$sources = Get-ChildItem src/main/java -Recurse -Filter *.java | ForEach-Object { $_.FullName }
New-Item -ItemType Directory -Force target/classes | Out-Null
javac --release 17 -d target/classes $sources
java -cp target/classes com.example.library.app.LibraryApp
```

The initial branch ID is `MAIN`. Add other branches from the menu before adding inventory to them.

## Features

- Add, update, remove, list, and search books by title, author, or ISBN.
- Register and update patrons, maintain borrowing history, and set genre preferences.
- Check books out and return them with branch and reservation checks.
- Manage multiple branch inventories and transfer available copies between branches.
- Reserve a borrowed copy, keep a FIFO queue, and notify the next patron when it is returned. The console observer displays notifications immediately.
- Recommend available books using borrowing history and explicit genre preferences.
- Log catalog, patron, transfer, reservation, and lending events with `java.util.logging`.

## Design

- `Book` and `Patron` encapsulate domain state. `Branch` owns its local inventory. `LibraryService` applies lending, reservation, and transfer rules. `LibraryApp` handles console input/output.
- Classes are grouped by responsibility: `com.example.library.app`, `.service`, `.model`, `.factory`, `.search`, and `.observer`.
- `BookFactory` uses the Factory pattern to create validated books.
- `BookSearchStrategy` uses the Strategy pattern to keep catalog search behavior replaceable.
- `AvailabilityObserver` uses the Observer pattern to notify subscribers when a reserved book becomes available.
- Maps provide ISBN, patron, branch, and reservation lookups; returned collection views are immutable.
- Responsibilities are separated across domain objects, the service, search strategy, observer, and console interface.

## Class diagram

```mermaid
classDiagram
    class LibraryApp
    class LibraryService {
      +addBranch(Branch)
      +transferBook(isbn, fromBranch, toBranch)
      +reserve(branchId, isbn, patronId)
      +checkout(branchId, isbn, patronId)
      +returnBook(branchId, isbn, patronId)
      +recommendations(patronId, branchId, limit) List~Book~
    }
    class Branch {
      -String id
      -String name
      -Map inventory
    }
    class Book {
      -String isbn
      -String title
      -String author
      -String genre
      -int publicationYear
      -boolean borrowed
    }
    class BookFactory
    class BookSearchStrategy {
      <<interface>>
      +search(books, query) List~Book~
    }
    class AnyFieldBookSearch
    class AvailabilityObserver {
      <<interface>>
      +onAvailability(patronId, isbn, branchId, message)
    }
    class Patron {
      -String id
      -String name
      -String email
      -Set preferredGenres
      -List borrowingHistory
    }
    class BorrowingRecord {
      +String isbn
      +String title
      +String genre
      +String branchId
      +LocalDate borrowedOn
      +LocalDate returnedOn
    }
    LibraryApp --> LibraryService
    LibraryService o-- Branch
    LibraryService o-- Patron
    Branch o-- Book
    BookFactory ..> Book : creates
    BookSearchStrategy <|.. AnyFieldBookSearch
    LibraryService --> BookSearchStrategy
    LibraryService --> AvailabilityObserver : notifies
    Patron *-- BorrowingRecord
```


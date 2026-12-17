package com.example.library.app;

import com.example.library.factory.BookFactory;
import com.example.library.model.Branch;
import com.example.library.model.Patron;
import com.example.library.service.LibraryService;

import java.util.NoSuchElementException;
import java.util.Scanner;

/** Small console interface for exercising the library service. */
public final class LibraryApp {
    private final LibraryService library = new LibraryService();
    private final Scanner input = new Scanner(System.in);

    private LibraryApp() {
        library.addAvailabilityObserver((patronId, isbn, branchId, message) ->
                System.out.println("\n[Notification for " + patronId + "] " + message + " ISBN " + isbn + " at " + branchId));
    }

    public static void main(String[] args) { new LibraryApp().run(); }
    private void run() {
        System.out.println("Library Management System");
        boolean running = true;
        while (running) {
            System.out.println("\n1. Add book (branch ID required)");
            System.out.println("2. Remove book");
            System.out.println("3. Update book");
            System.out.println("4. Search books");
            System.out.println("5. List branch books");
            System.out.println("6. Add patron");
            System.out.println("7. Update patron");
            System.out.println("8. List patrons");
            System.out.println("9. Checkout");
            System.out.println("10. Return");
            System.out.println("11. Patron history");
            System.out.println("12. Add branch");
            System.out.println("13. Transfer book");
            System.out.println("14. Reserve book");
            System.out.println("15. Recommendations");
            System.out.println("16. Set genre preference");
            System.out.println("17. List branches");
            System.out.println("0. Exit");
            String choice = ask("Choose: ");
            try {
                switch (choice) {
                    case "1" -> addBook(); case "2" -> library.removeBook(ask("Branch ID: "), ask("ISBN: "));
                    case "3" -> updateBook(); case "4" -> library.searchBooks(ask("Search title, author, or ISBN: ")).forEach(System.out::println);
                    case "5" -> {
                        String branch = askBranchId();
                        var books = library.getBooks(branch);
                        if (books.isEmpty()) System.out.println("No books found in branch " + branch + ".");
                        else books.forEach(System.out::println);
                        System.out.println("Available: " + library.availableBookCount(branch));
                    }
                    case "6" -> library.addPatron(new Patron(ask("Patron ID: "), ask("Name: "), ask("Email: ")));
                    case "7" -> library.updatePatron(ask("Patron ID: "), ask("Name: "), ask("Email: "));
                    case "8" -> library.getPatrons().forEach(System.out::println);
                    case "9" -> library.checkout(ask("Branch ID: "), ask("ISBN: "), ask("Patron ID: "));
                    case "10" -> library.returnBook(ask("Branch ID: "), ask("ISBN: "), ask("Patron ID: "));
                    case "11" -> history();
                    case "12" -> library.addBranch(new Branch(ask("New branch ID: "), ask("Branch name: ")));
                    case "13" -> library.transferBook(ask("ISBN: "), ask("From branch ID: "), ask("To branch ID: "));
                    case "14" -> library.reserve(ask("Branch ID: "), ask("ISBN: "), ask("Patron ID: "));
                    case "15" -> library.recommendations(ask("Patron ID: "), ask("Branch ID: "), Integer.parseInt(ask("Number of results: "))).forEach(System.out::println);
                    case "16" -> library.addRecommendationPreference(ask("Patron ID: "), ask("Preferred genre: "));
                    case "17" -> library.getBranches().forEach(System.out::println);
                    case "0" -> running = false;
                    default -> System.out.println("Choose one of the listed options.");
                }
            } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException ex) {
                System.out.println("Could not complete request: " + ex.getMessage());
            }
        }
        System.out.println("Goodbye.");
    }
    private void addBook() {
        String branch = askBranchId();
        library.addBook(branch, BookFactory.create(ask("Title: "), ask("Author: "), ask("ISBN: "), Integer.parseInt(ask("Publication year: ")), ask("Genre: ")));
        System.out.println("Book added to branch " + branch + ".");
    }
    private void updateBook() { String branch = ask("Branch ID: "); String isbn = ask("ISBN: "); library.updateBook(branch, isbn, ask("New title: "), ask("New author: "), Integer.parseInt(ask("New publication year: ")), ask("New genre: ")); }
    private void history() {
        String id = ask("Patron ID: ");
        Patron patron = library.getPatrons().stream().filter(p -> p.getId().equals(id)).findFirst().orElseThrow(() -> new NoSuchElementException("No patron found for ID " + id));
        patron.getBorrowingHistory().forEach(System.out::println);
    }
    private String ask(String prompt) { System.out.print(prompt); return input.nextLine().trim(); }
    private String askBranchId() {
        String branch = ask("Branch ID [MAIN]: ");
        return branch.isBlank() ? LibraryService.MAIN_BRANCH : branch;
    }
}

package com.example.library.service;

import com.example.library.model.Book;
import com.example.library.model.Branch;
import com.example.library.model.Patron;
import com.example.library.observer.AvailabilityObserver;
import com.example.library.search.AnyFieldBookSearch;
import com.example.library.search.BookSearchStrategy;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.logging.Logger;

/** Coordinates inventory, patrons, branch movement, lending, and reservations. */
public final class LibraryService {
    public static final String MAIN_BRANCH = "MAIN";
    private static final Logger LOG = Logger.getLogger(LibraryService.class.getName());
    private final Map<String, Branch> branches = new LinkedHashMap<>();
    private final Map<String, Patron> patrons = new LinkedHashMap<>();
    private final Map<String, List<String>> reservations = new LinkedHashMap<>();
    private final Map<String, String> readyForPatron = new LinkedHashMap<>();
    private final List<AvailabilityObserver> observers = new ArrayList<>();
    private final BookSearchStrategy searchStrategy = new AnyFieldBookSearch();

    public LibraryService() { addBranch(new Branch(MAIN_BRANCH, "Main Library")); }
    public void addBranch(Branch branch) {
        if (branches.putIfAbsent(branch.getId(), branch) != null) throw new IllegalArgumentException("Branch ID already exists.");
    }
    public Collection<Branch> getBranches() { return List.copyOf(branches.values()); }
    public void addBook(Book book) { addBook(MAIN_BRANCH, book); }
    public void addBook(String branchId, Book book) { requireBranch(branchId).add(book); LOG.info(() -> "Added " + book.getIsbn() + " at " + branchId); }
    public void removeBook(String isbn) { removeBook(MAIN_BRANCH, isbn); }
    public void removeBook(String branchId, String isbn) {
        Book book = requireBook(branchId, isbn);
        if (book.isBorrowed() || hasReservation(branchId, isbn)) throw new IllegalStateException("Return or clear reservations before removing this copy.");
        requireBranch(branchId).remove(isbn);
    }
    public void updateBook(String isbn, String title, String author, int year) { updateBook(MAIN_BRANCH, isbn, title, author, year, "General"); }
    public void updateBook(String branchId, String isbn, String title, String author, int year, String genre) {
        requireBook(branchId, isbn).updateDetails(title, author, year, genre);
    }
    public void addPatron(Patron patron) {
        if (patrons.putIfAbsent(patron.getId(), patron) != null) throw new IllegalArgumentException("A patron with that ID already exists.");
        LOG.info(() -> "Added patron " + patron.getId());
    }
    public void updatePatron(String id, String name, String email) { requirePatron(id).updateInformation(name, email); }
    public Collection<Book> getBooks() { return getBooks(MAIN_BRANCH); }
    public Collection<Book> getBooks(String branchId) { return requireBranch(branchId).getBooks(); }
    public Collection<Patron> getPatrons() { return List.copyOf(patrons.values()); }
    public List<Book> searchBooks(String query) {
        return searchStrategy.search(branches.values().stream().flatMap(b -> b.getBooks().stream()).toList(), query);
    }
    public void checkout(String isbn, String patronId) { checkout(MAIN_BRANCH, isbn, patronId); }
    public void checkout(String branchId, String isbn, String patronId) {
        Book book = requireBook(branchId, isbn); Patron patron = requirePatron(patronId);
        if (!book.isAvailable()) throw new IllegalStateException("That book is already checked out.");
        String key = key(branchId, isbn);
        String reservedFor = readyForPatron.get(key);
        if (reservedFor != null && !reservedFor.equals(patronId)) throw new IllegalStateException("This copy is reserved for patron " + reservedFor + ".");
        List<String> queue = reservations.get(key);
        boolean checkingOutReadyReservation = reservedFor != null;
        if (!checkingOutReadyReservation && queue != null && !queue.isEmpty() && !queue.get(0).equals(patronId)) {
            throw new IllegalStateException("This copy is reserved for patron " + queue.get(0) + ".");
        }
        if (checkingOutReadyReservation) readyForPatron.remove(key);
        else if (queue != null && !queue.isEmpty()) { queue.remove(0); if (queue.isEmpty()) reservations.remove(key); }
        book.markBorrowed(); patron.recordCheckout(book, branchId, LocalDate.now());
        LOG.info(() -> "Checked out " + isbn + " from " + branchId + " to " + patronId);
    }
    public void returnBook(String isbn, String patronId) { returnBook(MAIN_BRANCH, isbn, patronId); }
    public void returnBook(String branchId, String isbn, String patronId) {
        Book book = requireBook(branchId, isbn); Patron patron = requirePatron(patronId);
        if (book.isAvailable()) throw new IllegalStateException("That book is not checked out.");
        boolean borrowedByPatron = patron.getBorrowingHistory().stream().anyMatch(r -> r.isbn().equals(isbn) && r.branchId().equals(branchId) && r.returnedOn() == null);
        if (!borrowedByPatron) throw new IllegalStateException("This patron does not have that copy checked out.");
        book.markReturned(); patron.recordReturn(isbn, branchId, LocalDate.now());
        notifyNextReservation(branchId, isbn);
        LOG.info(() -> "Returned " + isbn + " at " + branchId + " from " + patronId);
    }
    public void transferBook(String isbn, String fromBranch, String toBranch) {
        Branch from = requireBranch(fromBranch), to = requireBranch(toBranch);
        Book book = requireBook(fromBranch, isbn);
        if (book.isBorrowed() || hasReservation(fromBranch, isbn)) throw new IllegalStateException("Return the book and clear reservations before transfer.");
        if (to.findBook(isbn) != null) throw new IllegalArgumentException("Destination branch already has this ISBN.");
        from.remove(isbn); to.add(book);
        LOG.info(() -> "Transferred " + isbn + " from " + fromBranch + " to " + toBranch);
    }
    public void addAvailabilityObserver(AvailabilityObserver observer) { observers.add(observer); }
    public void reserve(String branchId, String isbn, String patronId) {
        requireBook(branchId, isbn); requirePatron(patronId);
        String key = key(branchId, isbn); List<String> queue = reservations.computeIfAbsent(key, ignored -> new ArrayList<>());
        if (queue.contains(patronId) || patronId.equals(readyForPatron.get(key))) throw new IllegalStateException("Patron already has a reservation for this copy.");
        if (queue.isEmpty() && !requireBook(branchId, isbn).isBorrowed()) {
            readyForPatron.put(key, patronId);
            publish(patronId, isbn, branchId, "Reserved copy is available for pickup.");
        } else queue.add(patronId);
        LOG.info(() -> "Reservation placed for " + isbn + " by " + patronId);
    }
    public void addRecommendationPreference(String patronId, String genre) { requirePatron(patronId).addPreferredGenre(genre); }
    public List<Book> recommendations(String patronId, String branchId, int limit) {
        Patron patron = requirePatron(patronId); requireBranch(branchId);
        if (limit < 1) return List.of();
        Map<String, Integer> interests = new LinkedHashMap<>();
        patron.getBorrowingHistory().forEach(r -> interests.merge(r.genre().toLowerCase(), 1, Integer::sum));
        patron.getPreferredGenres().forEach(g -> interests.merge(g.toLowerCase(), 3, Integer::sum));
        Set<String> alreadyBorrowed = new LinkedHashSet<>();
        patron.getBorrowingHistory().forEach(r -> alreadyBorrowed.add(r.isbn()));
        return requireBranch(branchId).getBooks().stream().filter(Book::isAvailable)
                .filter(b -> !alreadyBorrowed.contains(b.getIsbn()))
                .sorted(Comparator.<Book>comparingInt(b -> interests.getOrDefault(b.getGenre().toLowerCase(), 0)).reversed().thenComparing(Book::getTitle))
                .limit(limit).toList();
    }
    public long availableBookCount() { return availableBookCount(MAIN_BRANCH); }
    public long availableBookCount(String branchId) { return requireBranch(branchId).getBooks().stream().filter(Book::isAvailable).count(); }

    private void notifyNextReservation(String branchId, String isbn) {
        String key = key(branchId, isbn); List<String> queue = reservations.get(key);
        if (queue != null && !queue.isEmpty()) {
            String patronId = queue.remove(0); if (queue.isEmpty()) reservations.remove(key);
            readyForPatron.put(key, patronId);
            publish(patronId, isbn, branchId, "Reserved book is now available for pickup.");
        }
    }
    private void publish(String patronId, String isbn, String branchId, String message) {
        observers.forEach(observer -> observer.onAvailability(patronId, isbn, branchId, message));
    }
    private boolean hasReservation(String branchId, String isbn) { String k = key(branchId, isbn); return readyForPatron.containsKey(k) || !reservations.getOrDefault(k, List.of()).isEmpty(); }
    private String key(String branchId, String isbn) { return branchId + "\u0000" + isbn; }
    private Branch requireBranch(String id) { Branch b = branches.get(id); if (b == null) throw new NoSuchElementException("No branch found for ID " + id); return b; }
    private Book requireBook(String branchId, String isbn) { Book book = requireBranch(branchId).findBook(isbn); if (book == null) throw new NoSuchElementException("No book found for ISBN " + isbn + " at " + branchId); return book; }
    private Patron requirePatron(String id) { Patron p = patrons.get(id); if (p == null) throw new NoSuchElementException("No patron found for ID " + id); return p; }
}

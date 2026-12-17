package com.example.library.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.Objects;

public final class Patron {
    private final String id;
    private String name;
    private String email;
    private final List<BorrowingRecord> borrowingHistory = new ArrayList<>();
    private final Set<String> preferredGenres = new LinkedHashSet<>();

    public Patron(String id, String name, String email) {
        this.id = requireText(id, "Patron ID");
        updateInformation(name, email);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public List<BorrowingRecord> getBorrowingHistory() { return Collections.unmodifiableList(borrowingHistory); }
    public Set<String> getPreferredGenres() { return Collections.unmodifiableSet(preferredGenres); }
    public void addPreferredGenre(String genre) {
        if (genre == null || genre.isBlank()) throw new IllegalArgumentException("Genre cannot be blank.");
        preferredGenres.add(genre.trim());
    }
    public void recordCheckout(Book book, String branchId, LocalDate date) { borrowingHistory.add(new BorrowingRecord(book.getIsbn(), book.getTitle(), book.getGenre(), branchId, date, null)); }
    public void recordReturn(String isbn, String branchId, LocalDate date) {
        for (int i = borrowingHistory.size() - 1; i >= 0; i--) {
            BorrowingRecord record = borrowingHistory.get(i);
            if (record.isbn().equals(isbn) && record.branchId().equals(branchId) && record.returnedOn() == null) {
                borrowingHistory.set(i, new BorrowingRecord(record.isbn(), record.title(), record.genre(), record.branchId(), record.borrowedOn(), date));
                return;
            }
        }
    }

    public void updateInformation(String name, String email) {
        this.name = requireText(name, "Name");
        this.email = requireText(email, "Email");
        if (!this.email.contains("@")) throw new IllegalArgumentException("Email must contain @.");
    }
    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field + " is required");
        if (value.isBlank()) throw new IllegalArgumentException(field + " cannot be blank.");
        return value.trim();
    }
    @Override public String toString() { return "%s — %s <%s>".formatted(id, name, email); }

    public record BorrowingRecord(String isbn, String title, String genre, String branchId, LocalDate borrowedOn, LocalDate returnedOn) { }
}

package com.example.library.model;

import java.util.Objects;

public final class Book {
    private final String isbn;
    private String title;
    private String author;
    private String genre;
    private int publicationYear;
    private boolean borrowed;

    public Book(String title, String author, String isbn, int publicationYear, String genre) {
        this.isbn = requireText(isbn, "ISBN");
        updateDetails(title, author, publicationYear, genre);
    }

    public String getIsbn() { return isbn; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public String getGenre() { return genre; }
    public int getPublicationYear() { return publicationYear; }
    public boolean isBorrowed() { return borrowed; }
    public boolean isAvailable() { return !borrowed; }

    public void updateDetails(String title, String author, int publicationYear) {
        updateDetails(title, author, publicationYear, genre == null ? "General" : genre);
    }
    public void updateDetails(String title, String author, int publicationYear, String genre) {
        this.title = requireText(title, "Title");
        this.author = requireText(author, "Author");
        if (publicationYear < 0) throw new IllegalArgumentException("Publication year cannot be negative.");
        this.publicationYear = publicationYear;
        this.genre = requireText(genre, "Genre");
    }

    public void markBorrowed() { borrowed = true; }
    public void markReturned() { borrowed = false; }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field + " is required");
        if (value.isBlank()) throw new IllegalArgumentException(field + " cannot be blank.");
        return value.trim();
    }

    @Override public String toString() {
        return "%s — %s (%d, %s) [ISBN: %s, %s]".formatted(title, author, publicationYear, genre, isbn, isAvailable() ? "Available" : "Borrowed");
    }
}

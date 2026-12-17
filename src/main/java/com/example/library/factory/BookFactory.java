package com.example.library.factory;

import com.example.library.model.Book;

/** Factory pattern: centralizes validation and construction of catalog books. */
public final class BookFactory {
    private BookFactory() { }

    public static Book create(String title, String author, String isbn, int publicationYear) {
        return create(title, author, isbn, publicationYear, "General");
    }
    public static Book create(String title, String author, String isbn, int publicationYear, String genre) {
        return new Book(title, author, isbn, publicationYear, genre);
    }
}

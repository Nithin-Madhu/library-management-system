package com.example.library.search;

import com.example.library.model.Book;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

/** Searches the catalog by a title, author, or ISBN fragment. */
public final class AnyFieldBookSearch implements BookSearchStrategy {
    @Override public List<Book> search(Collection<Book> books, String query) {
        String needle = query.toLowerCase(Locale.ROOT);
        return books.stream().filter(b -> b.getTitle().toLowerCase(Locale.ROOT).contains(needle)
                || b.getAuthor().toLowerCase(Locale.ROOT).contains(needle)
                || b.getIsbn().toLowerCase(Locale.ROOT).contains(needle)).toList();
    }
}

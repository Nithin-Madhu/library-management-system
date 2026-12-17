package com.example.library.search;

import com.example.library.model.Book;

import java.util.Collection;
import java.util.List;

/** Strategy pattern: search behavior can be replaced without changing the catalog service. */
@FunctionalInterface
public interface BookSearchStrategy {
    List<Book> search(Collection<Book> books, String query);
}

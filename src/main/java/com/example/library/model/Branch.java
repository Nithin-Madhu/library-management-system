package com.example.library.model;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A physical branch with its own copy of each catalog item. */
public final class Branch {
    private final String id;
    private final String name;
    private final Map<String, Book> inventory = new LinkedHashMap<>();
    public Branch(String id, String name) {
        if (id == null || id.isBlank() || name == null || name.isBlank()) throw new IllegalArgumentException("Branch ID and name are required.");
        this.id = id.trim(); this.name = name.trim();
    }
    public String getId() { return id; }
    public String getName() { return name; }
    public Collection<Book> getBooks() { return List.copyOf(inventory.values()); }
    public Book findBook(String isbn) { return inventory.get(isbn); }
    public void add(Book book) { if (inventory.putIfAbsent(book.getIsbn(), book) != null) throw new IllegalArgumentException("That branch already has this ISBN."); }
    public Book remove(String isbn) { return inventory.remove(isbn); }
    @Override public String toString() { return id + " — " + name + " (" + inventory.size() + " books)"; }
}

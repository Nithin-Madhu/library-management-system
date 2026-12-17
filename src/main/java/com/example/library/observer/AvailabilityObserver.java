package com.example.library.observer;

/** Observer pattern: subscribers receive a message when a reserved copy becomes available. */
@FunctionalInterface
public interface AvailabilityObserver {
    void onAvailability(String patronId, String isbn, String branchId, String message);
}

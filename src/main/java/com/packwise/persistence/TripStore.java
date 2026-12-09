package com.packwise.persistence;

import java.util.Optional;

/**
 * Where a trip is kept between runs of the application.
 * Callers depend on this interface, not on the file format (Dependency Inversion).
 */
public interface TripStore {
    void save(TripSnapshot snapshot);

    /** The last saved trip, or empty if nothing has been saved yet. */
    Optional<TripSnapshot> load();
}

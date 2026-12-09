package com.packwise.persistence;

import com.packwise.model.Trip;
import com.packwise.service.TripObserver;

/**
 * Observer that saves the trip after every change, so nothing is lost when the app stops.
 * A failed save is reported but never blocks what the traveler was doing.
 */
public class TripAutoSaver implements TripObserver {
    private final TripStore store;

    public TripAutoSaver(TripStore store) {
        if (store == null) {
            throw new IllegalArgumentException("A trip store is required.");
        }
        this.store = store;
    }

    @Override
    public void onTripUpdated(Trip trip) {
        try {
            store.save(TripSnapshot.from(trip));
        } catch (RuntimeException e) {
            System.err.println("PackWise: " + e.getMessage());
        }
    }
}

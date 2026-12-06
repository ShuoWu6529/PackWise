package com.packwise.service;

import com.packwise.model.Trip;

/**
 * Observer interface notified whenever items or luggage containers change in a TripSession.
 */
public interface TripObserver {
    void onTripUpdated(Trip trip);
}

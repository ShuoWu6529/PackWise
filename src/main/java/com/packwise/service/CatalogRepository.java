package com.packwise.service;

import com.packwise.model.Destination;
import com.packwise.model.ItemTemplate;

import java.util.List;
import java.util.Optional;

/**
 * Abstraction over where destinations and starter-item templates come from.
 * TripSession depends on this interface, not on the JSON-file implementation (Dependency Inversion).
 */
public interface CatalogRepository {
    List<Destination> getDestinations();

    Optional<Destination> findDestinationByCode(String code);

    List<ItemTemplate> getItemTemplates();
}

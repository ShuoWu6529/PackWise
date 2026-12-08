package com.packwise.web.dto;

import com.packwise.model.Destination;
import com.packwise.model.ItemTag;
import com.packwise.model.Season;
import com.packwise.model.TripPurpose;
import com.packwise.policy.AirlinePolicy;

import java.util.List;

/**
 * JSON body of GET /api/catalog: every option the trip form and add-item form can offer.
 */
public record CatalogResponse(List<Destination> destinations, List<AirlinePolicy> airlineTiers,
                              List<Season> seasons, List<TripPurpose> purposes, List<ItemTag> tags) {
}

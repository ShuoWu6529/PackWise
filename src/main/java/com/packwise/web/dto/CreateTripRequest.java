package com.packwise.web.dto;

import com.packwise.model.Season;
import com.packwise.model.TripPurpose;

/**
 * JSON body of POST /api/trip. Converts its own text fields into domain enums.
 */
public record CreateTripRequest(String destinationCode, String season, String purpose,
                                int durationDays, String airlineTier) {

    public Season toSeason() {
        return EnumParser.parse(Season.class, season, "season");
    }

    public TripPurpose toPurpose() {
        return EnumParser.parse(TripPurpose.class, purpose, "trip purpose");
    }
}

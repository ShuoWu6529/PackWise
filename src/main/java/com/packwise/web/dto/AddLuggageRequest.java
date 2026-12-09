package com.packwise.web.dto;

/**
 * JSON body of POST /api/luggage: the kind of bag to add (PERSONAL_ITEM, CARRY_ON or CHECKED_BAG).
 */
public record AddLuggageRequest(String category) {
}

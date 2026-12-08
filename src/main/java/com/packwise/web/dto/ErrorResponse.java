package com.packwise.web.dto;

/**
 * JSON body returned when a request fails.
 */
public record ErrorResponse(String error) {
}

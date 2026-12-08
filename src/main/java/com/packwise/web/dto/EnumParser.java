package com.packwise.web.dto;

/**
 * Turns request text into enum constants, reporting bad input as IllegalArgumentException
 * (which the API maps to HTTP 400).
 */
final class EnumParser {
    private EnumParser() {
    }

    static <E extends Enum<E>> E parse(Class<E> type, String value, String fieldLabel) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing " + fieldLabel + ".");
        }
        try {
            return Enum.valueOf(type, value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown " + fieldLabel + ": " + value);
        }
    }
}

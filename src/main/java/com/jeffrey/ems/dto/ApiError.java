package com.jeffrey.ems.dto;

import java.time.Instant;
import java.util.Map;

/** Consistent error body returned by the API. */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        Map<String, String> fieldErrors) {
}

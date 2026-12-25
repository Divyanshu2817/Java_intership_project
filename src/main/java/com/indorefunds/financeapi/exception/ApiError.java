package com.indorefunds.financeapi.exception;

import java.time.Instant;
import java.util.List;

/** Uniform error body returned for every failure. Never contains stack traces or SQL. */
public record ApiError(String timestamp, int status, String error, String message, String path, List<String> details) {
    public static ApiError of(int status, String error, String message, String path, List<String> details) {
        return new ApiError(Instant.now().toString(), status, error, message, path, details);
    }
}

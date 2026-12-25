package com.indorefunds.financeapi.security;

import com.indorefunds.financeapi.exception.ApiError;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import java.io.IOException;
import java.util.List;

/** Writes the same ApiError JSON from servlet filters (which sit outside @RestControllerAdvice). */
public final class ErrorResponseWriter {
    private ErrorResponseWriter() {}

    public static void write(ObjectMapper mapper, HttpServletResponse res, HttpStatus status, String message, String path)
            throws IOException {
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        mapper.writeValue(res.getOutputStream(), ApiError.of(status.value(), status.getReasonPhrase(), message, path, List.of()));
    }
}

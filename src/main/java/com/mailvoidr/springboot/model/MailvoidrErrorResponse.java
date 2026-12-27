package com.mailvoidr.springboot.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record MailvoidrErrorResponse(
        boolean success,
        String error,
        String message,
        Map<String, Object> errors,
        List<BatchEmailResult> results
) {
}

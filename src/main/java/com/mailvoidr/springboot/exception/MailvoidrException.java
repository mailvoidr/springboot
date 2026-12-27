package com.mailvoidr.springboot.exception;

import com.mailvoidr.springboot.model.BatchEmailResult;
import org.springframework.http.HttpStatusCode;

import java.util.Collections;
import java.util.List;
import java.util.Map;

public class MailvoidrException extends RuntimeException {
    private final HttpStatusCode statusCode;
    private final Map<String, Object> errors;
    private final List<BatchEmailResult> results;

    public MailvoidrException(String message) {
        this(message, null, Collections.emptyMap());
    }

    public MailvoidrException(String message, HttpStatusCode statusCode) {
        this(message, statusCode, Collections.emptyMap());
    }

    public MailvoidrException(String message, HttpStatusCode statusCode, Map<String, Object> errors) {
        this(message, statusCode, errors, null);
    }

    public MailvoidrException(
            String message, HttpStatusCode statusCode, Map<String, Object> errors, List<BatchEmailResult> results) {
        super(message);
        this.statusCode = statusCode;
        this.errors = errors == null ? Collections.emptyMap() : Map.copyOf(errors);
        this.results = results == null ? List.of() : List.copyOf(results);
    }

    public MailvoidrException(String message, Throwable cause) {
        super(message, cause);
        this.statusCode = null;
        this.errors = Collections.emptyMap();
        this.results = List.of();
    }

    /** Null when there was no response, for example on a timeout. */
    public HttpStatusCode getStatusCode() {
        return statusCode;
    }

    public Map<String, Object> getErrors() {
        return errors;
    }

    /** Why each email was refused, when {@code sendBatch} had none accepted. Otherwise empty. */
    public List<BatchEmailResult> getResults() {
        return results;
    }
}

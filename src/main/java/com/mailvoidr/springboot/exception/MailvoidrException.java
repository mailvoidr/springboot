package com.mailvoidr.springboot.exception;

import org.springframework.http.HttpStatusCode;

import java.util.Collections;
import java.util.Map;

public class MailvoidrException extends RuntimeException {
    private final HttpStatusCode statusCode;
    private final Map<String, Object> errors;

    public MailvoidrException(String message) {
        this(message, null, Collections.emptyMap());
    }

    public MailvoidrException(String message, HttpStatusCode statusCode) {
        this(message, statusCode, Collections.emptyMap());
    }

    public MailvoidrException(String message, HttpStatusCode statusCode, Map<String, Object> errors) {
        super(message);
        this.statusCode = statusCode;
        this.errors = errors == null ? Collections.emptyMap() : Map.copyOf(errors);
    }

    public MailvoidrException(String message, Throwable cause) {
        super(message, cause);
        this.statusCode = null;
        this.errors = Collections.emptyMap();
    }

    /** Null when there was no response, for example on a timeout. */
    public HttpStatusCode getStatusCode() {
        return statusCode;
    }

    public Map<String, Object> getErrors() {
        return errors;
    }
}

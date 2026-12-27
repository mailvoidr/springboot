package com.mailvoidr.springboot.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

/**
 * The result of one email in a batch.
 *
 * @param index position of the email in the list you sent, from 0
 * @param id set when the email was accepted, like {@code messageId} and {@code status}
 * @param statusCode set when it was refused: the status it would have had if sent alone, e.g. 402 or 422
 * @param error why it was refused
 * @param errors validation messages per field; may be null
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BatchEmailResult(
        int index,
        boolean success,
        String id,
        @JsonProperty("message_id") String messageId,
        String status,
        @JsonProperty("status_code") Integer statusCode,
        String error,
        Map<String, List<String>> errors
) {
}

package com.mailvoidr.springboot.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * The result of a batch.
 *
 * @param success true only when every email was accepted
 * @param results one per email, in the order you sent them
 * @param emailUsage live keys only
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SendBatchResponse(
        boolean success,
        int accepted,
        int rejected,
        List<BatchEmailResult> results,
        @JsonProperty("email_usage") EmailUsage emailUsage
) {
}

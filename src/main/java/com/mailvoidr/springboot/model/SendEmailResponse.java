package com.mailvoidr.springboot.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SendEmailResponse(
        boolean success,
        String id,
        @JsonProperty("message_id") String messageId,
        String status,
        @JsonProperty("email_usage") EmailUsage emailUsage
) {
}

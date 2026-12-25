package com.mailvoidr.springboot.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Delivery state of one recipient. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EmailRecipient(
        String address,
        String type,
        String status,
        int attempts,
        @JsonProperty("smtp_code") Integer smtpCode,
        String response,
        @JsonProperty("delivered_at") String deliveredAt,
        @JsonProperty("failed_at") String failedAt,
        @JsonProperty("bounced_at") String bouncedAt
) {
}

package com.mailvoidr.springboot.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EmailSend(
        boolean success,
        String id,
        @JsonProperty("message_id") String messageId,
        String status,
        String from,
        List<String> to,
        String subject,
        String error,
        @JsonProperty("queued_at") String queuedAt,
        @JsonProperty("sent_at") String sentAt,
        @JsonProperty("bounced_at") String bouncedAt,
        List<EmailRecipient> recipients
) {
}

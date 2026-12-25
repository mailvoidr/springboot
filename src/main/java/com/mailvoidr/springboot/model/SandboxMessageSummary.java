package com.mailvoidr.springboot.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** One row of the sandbox message list. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SandboxMessageSummary(
        String id,
        String subject,
        String from,
        String to,
        String preview,
        @JsonProperty("is_read") boolean isRead,
        @JsonProperty("attachments_count") int attachmentsCount,
        @JsonProperty("created_at") String createdAt,
        @JsonProperty("spam_score") Double spamScore,
        @JsonProperty("html_support_score") Double htmlSupportScore
) {
}

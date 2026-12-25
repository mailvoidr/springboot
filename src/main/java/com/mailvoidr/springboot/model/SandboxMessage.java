package com.mailvoidr.springboot.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

/** A captured message with its content, headers and spam check. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SandboxMessage(
        String id,
        String subject,
        String from,
        String to,
        String cc,
        String bcc,
        @JsonProperty("html_body") String htmlBody,
        @JsonProperty("text_body") String textBody,
        Long size,
        @JsonProperty("is_read") boolean isRead,
        @JsonProperty("created_at") String createdAt,
        List<Map<String, Object>> attachments,
        List<Map<String, Object>> headers,
        Map<String, Object> analysis
) {
}

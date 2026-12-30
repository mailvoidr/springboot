package com.mailvoidr.springboot.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * A file on an email.
 *
 * @param filename    name the recipient sees, e.g. "invoice.pdf"
 * @param content     the file itself; it is sent as base64 for you
 * @param contentType worked out from the filename when null
 * @param contentId   shows the file inside the HTML instead, as {@code <img src="cid:your-id">}
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record Attachment(
        String filename,
        byte[] content,
        @JsonProperty("content_type") String contentType,
        @JsonProperty("content_id") String contentId
) {
    public Attachment(String filename, byte[] content) {
        this(filename, content, null, null);
    }
}

package com.mailvoidr.springboot.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Page position in a list. {@code nextCursor} is null on the last page. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PageMeta(
        @JsonProperty("per_page") int perPage,
        @JsonProperty("next_cursor") String nextCursor,
        @JsonProperty("prev_cursor") String prevCursor
) {
}

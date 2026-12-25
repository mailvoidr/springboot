package com.mailvoidr.springboot.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/** One page of sandbox messages. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SandboxMessageList(
        List<SandboxMessageSummary> data,
        PageMeta meta
) {
}

package com.mailvoidr.springboot;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.mailvoidr.springboot.exception.MailvoidrException;
import com.mailvoidr.springboot.model.EmailSend;
import com.mailvoidr.springboot.model.MailvoidrErrorResponse;
import com.mailvoidr.springboot.model.SandboxMessage;
import com.mailvoidr.springboot.model.SandboxMessageList;
import com.mailvoidr.springboot.model.SendEmailRequest;
import com.mailvoidr.springboot.model.SendEmailResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

public class MailvoidrClient {
    private final RestClient restClient;
    private final MailvoidrProperties properties;

    public MailvoidrClient(MailvoidrProperties properties) {
        this(properties, createRestClient(properties));
    }

    MailvoidrClient(MailvoidrProperties properties, RestClient restClient) {
        if (properties.getApiKey() == null || properties.getApiKey().isBlank()) {
            throw new MailvoidrException("MAILVOIDR_API_KEY is not configured.");
        }

        if (properties.getBaseUrl() == null || properties.getBaseUrl().isBlank()) {
            throw new MailvoidrException("mailvoidr.base-url is not configured.");
        }

        this.properties = properties;
        this.restClient = restClient;
    }

    private static RestClient createRestClient(MailvoidrProperties properties) {
        if (properties.getApiKey() == null || properties.getApiKey().isBlank()) {
            throw new MailvoidrException("MAILVOIDR_API_KEY is not configured.");
        }

        if (properties.getBaseUrl() == null || properties.getBaseUrl().isBlank()) {
            throw new MailvoidrException("mailvoidr.base-url is not configured.");
        }

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout((int) MailvoidrDefaults.TIMEOUT.toMillis());
        requestFactory.setReadTimeout((int) MailvoidrDefaults.TIMEOUT.toMillis());

        return RestClient.builder()
                .baseUrl(trimTrailingSlash(properties.getBaseUrl()))
                .defaultHeader("Authorization", "Bearer " + properties.getApiKey())
                .defaultHeader("User-Agent", "mailvoidr-springboot/" + MailvoidrDefaults.VERSION)
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .requestFactory(requestFactory)
                .build();
    }

    /**
     * Send an email. A test key captures it in your sandbox; a live key delivers it.
     */
    public SendEmailResponse send(SendEmailRequest request) {
        return send(request, null);
    }

    /**
     * Send an email that is safe to repeat: the same key returns the first result for
     * 24 hours and doesn't send again.
     */
    public SendEmailResponse send(SendEmailRequest request, String idempotencyKey) {
        SendEmailRequest payload = withDefaults(request);
        boolean hasKey = idempotencyKey != null && !idempotencyKey.isBlank();

        return exchange(hasKey, () -> restClient.post()
                .uri("/mail/send")
                .headers(headers -> {
                    if (hasKey) {
                        headers.set("Idempotency-Key", idempotencyKey);
                    }
                })
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(SendEmailResponse.class));
    }

    /** Delivery status of a live send. Needs a live key. */
    public EmailSend getSend(String id) {
        return exchange(true, () -> restClient.get()
                .uri("/mail/sends/{id}", id)
                .retrieve()
                .body(EmailSend.class));
    }

    /** Newest sandbox messages. Needs a test key. */
    public SandboxMessageList messages() {
        return messages(null, false, null);
    }

    /**
     * One page of sandbox messages, newest first. Needs a test key.
     *
     * @param search matches subject, sender and recipient; may be null
     * @param unreadOnly only return unread messages
     * @param cursor {@code meta().nextCursor()} from the previous page; may be null
     */
    public SandboxMessageList messages(String search, boolean unreadOnly, String cursor) {
        return exchange(true, () -> restClient.get()
                .uri(uri -> uri.path("/sandbox/messages")
                        .queryParamIfPresent("search", present(search).map(value -> "{search}"))
                        .queryParamIfPresent("unread", unreadOnly ? Optional.of("true") : Optional.empty())
                        .queryParamIfPresent("cursor", present(cursor).map(value -> "{cursor}"))
                        .build(Map.of("search", search == null ? "" : search, "cursor", cursor == null ? "" : cursor)))
                .retrieve()
                .body(SandboxMessageList.class));
    }

    /** One sandbox message with its content. Marks it as read. Needs a test key. */
    public SandboxMessage message(String id) {
        return field(exchange(true, () -> restClient.get()
                .uri("/sandbox/messages/{id}", id)
                .retrieve()
                .body(MessageResponse.class)).message());
    }

    /** The full MIME source of a sandbox message. Needs a test key. */
    public String messageRaw(String id) {
        return field(exchange(true, () -> restClient.get()
                .uri("/sandbox/messages/{id}/raw", id)
                .retrieve()
                .body(RawResponse.class)).raw());
    }

    /** Mark every sandbox message as read. Returns how many changed. Needs a test key. */
    public int markAllMessagesRead() {
        return exchange(false, () -> restClient.post()
                .uri("/sandbox/messages/mark-all-read")
                .retrieve()
                .body(CountResponse.class)).count();
    }

    /** Delete every sandbox message. Returns how many were deleted. Needs a test key. */
    public int clearMessages() {
        return exchange(false, () -> restClient.delete()
                .uri("/sandbox/messages")
                .retrieve()
                .body(CountResponse.class)).count();
    }

    /**
     * Create a newsletter audience. Double opt-in is on unless {@code double_opt_in} is false.
     * Needs a live key with the audiences scope.
     *
     * @param audience API fields: name, description, double_opt_in, from_name, from_email
     */
    public Map<String, Object> createAudience(Map<String, Object> audience) {
        return field(create(audience, "/mail/audiences").audience());
    }

    /**
     * Add someone to an audience. With double opt-in they get a confirmation email and stay
     * "pending" until they confirm. Needs a live key with the audiences scope.
     *
     * @param subscriber API fields: email, first_name, last_name, fields, tags, consent_attested, consent_text
     */
    public Map<String, Object> addSubscriber(String audienceId, Map<String, Object> subscriber) {
        return field(create(subscriber, "/mail/audiences/{id}/subscribers", audienceId).subscriber());
    }

    /**
     * Save a draft campaign. You send it from the Mailvoidr dashboard. Needs a live key with
     * the campaigns scope.
     *
     * @param campaign API fields such as name, audience_id, from, subject, html
     */
    public Map<String, Object> createCampaign(Map<String, Object> campaign) {
        return field(create(campaign, "/mail/campaigns").campaign());
    }

    private CreatedResponse create(Map<String, Object> body, String uri, Object... variables) {
        return exchange(false, () -> restClient.post()
                .uri(uri, variables)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(CreatedResponse.class));
    }

    private SendEmailRequest withDefaults(SendEmailRequest request) {
        String from = present(request.from()).orElse(properties.getFromAddress());
        String fromName = present(request.fromName()).orElse(present(properties.getFromName()).orElse(null));

        return new SendEmailRequest(
                from,
                fromName,
                request.to(),
                request.subject(),
                request.html(),
                request.text(),
                request.cc(),
                request.bcc(),
                request.replyTo(),
                request.templateId(),
                request.templateVersionId(),
                request.variables(),
                request.trackOpens(),
                request.trackClicks()
        );
    }

    private static Optional<String> present(String value) {
        return Optional.ofNullable(value).filter(text -> !text.isBlank());
    }

    private static <T> T field(T value) {
        if (value == null) {
            throw new MailvoidrException("Mailvoidr API returned an unexpected response.");
        }
        return value;
    }

    private static String trimTrailingSlash(String baseUrl) {
        return baseUrl.replaceAll("/+$", "");
    }

    /**
     * Retries after a network error, 429 or 5xx, but only when {@code canRetry} says that
     * repeating the request is harmless.
     */
    private <T> T exchange(boolean canRetry, Supplier<T> request) {
        for (int attempt = 1; ; attempt++) {
            boolean retry = canRetry && attempt <= MailvoidrDefaults.MAX_RETRIES;
            try {
                return field(request.get());
            } catch (RestClientResponseException exception) {
                int status = exception.getStatusCode().value();
                if (!retry || (status != 429 && status < 500)) {
                    throw toException(exception);
                }
                pause(delay(attempt, exception.getResponseHeaders()));
            } catch (ResourceAccessException exception) {
                if (!retry) {
                    throw new MailvoidrException("Could not reach Mailvoidr: " + exception.getMessage(), exception);
                }
                pause(delay(attempt, null));
            } catch (RestClientException exception) {
                throw new MailvoidrException("Could not read the response from Mailvoidr.", exception);
            }
        }
    }

    private static MailvoidrException toException(RestClientResponseException exception) {
        MailvoidrErrorResponse error = null;
        try {
            error = exception.getResponseBodyAs(MailvoidrErrorResponse.class);
        } catch (RuntimeException ignored) {
            // Not JSON, for example an HTML page from a proxy. The status still says enough.
        }

        String message = error == null ? null
                : present(error.error()).orElse(present(error.message()).orElse(null));
        if (message == null) {
            message = "Mailvoidr API request failed (HTTP " + exception.getStatusCode().value() + ").";
        }
        return new MailvoidrException(message, exception.getStatusCode(), error == null ? null : error.errors());
    }

    private static long delay(int attempt, HttpHeaders headers) {
        String retryAfter = headers == null ? null : headers.getFirst("Retry-After");
        if (retryAfter != null && retryAfter.matches("\\d{1,9}")) {
            return Math.min(Long.parseLong(retryAfter), 30) * 1000;
        }
        return (500L << (attempt - 1)) + ThreadLocalRandom.current().nextLong(250);
    }

    void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new MailvoidrException("Interrupted while waiting to retry.", exception);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record MessageResponse(SandboxMessage message) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record RawResponse(String raw) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record CountResponse(int count) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record CreatedResponse(Map<String, Object> audience, Map<String, Object> subscriber, Map<String, Object> campaign) {
    }
}

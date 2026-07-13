package com.mailvoidr.springboot;

import com.mailvoidr.springboot.exception.MailvoidrException;
import com.mailvoidr.springboot.model.EmailSend;
import com.mailvoidr.springboot.model.MailvoidrErrorResponse;
import com.mailvoidr.springboot.model.SendEmailRequest;
import com.mailvoidr.springboot.model.SendEmailResponse;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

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
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .requestFactory(requestFactory)
                .build();
    }

    public SendEmailResponse send(SendEmailRequest request) {
        return exchange(() -> restClient.post()
                .uri("/mail/send")
                .contentType(MediaType.APPLICATION_JSON)
                .body(withDefaults(request))
                .retrieve()
                .body(SendEmailResponse.class));
    }

    public EmailSend getSend(long id) {
        return getSend(Long.toString(id));
    }

    public EmailSend getSend(String id) {
        return exchange(() -> restClient.get()
                .uri("/mail/sends/{id}", id)
                .retrieve()
                .body(EmailSend.class));
    }

    private SendEmailRequest withDefaults(SendEmailRequest request) {
        String from = request.from();
        if (from == null || from.isBlank()) {
            from = properties.getFromAddress();
        }

        String fromName = request.fromName();
        if ((fromName == null || fromName.isBlank()) && properties.getFromName() != null && !properties.getFromName().isBlank()) {
            fromName = properties.getFromName();
        }

        if (from.equals(request.from()) && fromName == request.fromName()) {
            return request;
        }

        return SendEmailRequest.builder()
                .from(from)
                .fromName(fromName)
                .to(request.to())
                .subject(request.subject())
                .html(request.html())
                .text(request.text())
                .cc(request.cc())
                .bcc(request.bcc())
                .replyTo(request.replyTo())
                .templateId(request.templateId())
                .templateVersionId(request.templateVersionId())
                .variables(request.variables())
                .trackOpens(request.trackOpens())
                .trackClicks(request.trackClicks())
                .build();
    }

    private static String trimTrailingSlash(String baseUrl) {
        if (baseUrl.endsWith("/")) {
            return baseUrl.substring(0, baseUrl.length() - 1);
        }

        return baseUrl;
    }

    private <T> T exchange(RestClientSupplier<T> supplier) {
        try {
            T body = supplier.get();
            if (body == null) {
                throw new MailvoidrException("Mailvoidr API returned an empty response.");
            }
            return body;
        } catch (RestClientResponseException exception) {
            MailvoidrErrorResponse error = exception.getResponseBodyAs(MailvoidrErrorResponse.class);
            String message = error != null && error.error() != null && !error.error().isBlank()
                    ? error.error()
                    : "Mailvoidr API request failed.";
            throw new MailvoidrException(message, exception.getStatusCode(), error == null ? null : error.errors());
        } catch (MailvoidrException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new MailvoidrException(exception.getMessage());
        }
    }

    @FunctionalInterface
    private interface RestClientSupplier<T> {
        T get();
    }
}

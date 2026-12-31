package com.mailvoidr.springboot.adapter;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.mailvoidr.springboot.model.Attachment;
import com.mailvoidr.springboot.model.SendEmailRequest;

import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Converts SendGrid v3 mail payloads into Mailvoidr {@link SendEmailRequest} objects.
 */
public final class SendGridEmailAdapter {
    private SendGridEmailAdapter() {
    }

    public static SendEmailRequest toSendEmailRequest(SendGridMailRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("SendGrid payload is required.");
        }

        String from = resolveFromEmail(request.from());
        String fromName = resolveFromName(request.from());
        List<String> to = resolveRecipientEmails(request.personalizations(), "to");
        List<String> cc = resolveRecipientEmails(request.personalizations(), "cc");
        List<String> bcc = resolveRecipientEmails(request.personalizations(), "bcc");
        String subject = request.subject();
        String html = extractContent(request.content(), "text/html");
        String text = extractContent(request.content(), "text/plain");
        String replyTo = resolveReplyTo(request.replyTo());

        return SendEmailRequest.builder()
                .from(from)
                .fromName(fromName)
                .to(to)
                .cc(cc.isEmpty() ? null : cc)
                .bcc(bcc.isEmpty() ? null : bcc)
                .subject(subject)
                .html(html)
                .text(text)
                .replyTo(replyTo)
                .attachments(resolveAttachments(request.attachments()))
                .headers(resolveHeaders(request))
                .build();
    }

    private static String resolveFromEmail(SendGridAddress from) {
        if (from == null || from.email() == null || from.email().isBlank()) {
            throw new IllegalArgumentException("SendGrid payload is missing from.email.");
        }

        return from.email();
    }

    private static String resolveFromName(SendGridAddress from) {
        if (from == null || from.name() == null || from.name().isBlank()) {
            return null;
        }

        return from.name();
    }

    private static List<String> resolveRecipientEmails(List<SendGridPersonalization> personalizations, String field) {
        if (personalizations == null) {
            return List.of();
        }

        List<String> recipients = new ArrayList<>();

        for (SendGridPersonalization personalization : personalizations) {
            List<SendGridAddress> addresses = switch (field) {
                case "cc" -> personalization.cc();
                case "bcc" -> personalization.bcc();
                default -> personalization.to();
            };

            if (addresses == null) {
                continue;
            }

            for (SendGridAddress address : addresses) {
                if (address == null || address.email() == null || address.email().isBlank()) {
                    continue;
                }

                recipients.add(address.email());
            }
        }

        return recipients;
    }

    private static String extractContent(List<SendGridContent> content, String type) {
        if (content == null) {
            return null;
        }

        for (SendGridContent part : content) {
            if (part != null && type.equalsIgnoreCase(part.type()) && part.value() != null && !part.value().isBlank()) {
                return part.value();
            }
        }

        return null;
    }

    private static List<Attachment> resolveAttachments(List<SendGridAttachment> attachments) {
        if (attachments == null || attachments.isEmpty()) {
            return null;
        }

        return attachments.stream()
                .map(file -> {
                    if (file == null || file.content() == null || file.filename() == null) {
                        throw new IllegalArgumentException("SendGrid attachments need content and a filename.");
                    }

                    boolean inline = "inline".equalsIgnoreCase(file.disposition());

                    return new Attachment(
                            file.filename(),
                            Base64.getMimeDecoder().decode(file.content()),
                            file.type(),
                            inline ? file.contentId() : null
                    );
                })
                .toList();
    }

    /** SendGrid allows headers on the whole email and on a personalization, which wins. */
    private static Map<String, String> resolveHeaders(SendGridMailRequest request) {
        Map<String, String> headers = new LinkedHashMap<>();

        if (request.headers() != null) {
            headers.putAll(request.headers());
        }

        if (request.personalizations() != null) {
            for (SendGridPersonalization personalization : request.personalizations()) {
                if (personalization.headers() != null) {
                    headers.putAll(personalization.headers());
                }
            }
        }

        return headers.isEmpty() ? null : headers;
    }

    private static String resolveReplyTo(Object replyTo) {
        if (replyTo == null) {
            return null;
        }

        if (replyTo instanceof String email && !email.isBlank()) {
            return email;
        }

        if (replyTo instanceof SendGridAddress address && address.email() != null && !address.email().isBlank()) {
            return address.email();
        }

        if (replyTo instanceof Map<?, ?> map) {
            Object email = map.get("email");
            if (email instanceof String value && !value.isBlank()) {
                return value;
            }
        }

        return null;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SendGridMailRequest(
            SendGridAddress from,
            String subject,
            List<SendGridPersonalization> personalizations,
            List<SendGridContent> content,
            @JsonProperty("reply_to") Object replyTo,
            List<SendGridAttachment> attachments,
            Map<String, String> headers
    ) {
        public SendGridMailRequest(
                SendGridAddress from,
                String subject,
                List<SendGridPersonalization> personalizations,
                List<SendGridContent> content,
                Object replyTo
        ) {
            this(from, subject, personalizations, content, replyTo, null, null);
        }

        public SendGridMailRequest(
                SendGridAddress from,
                String subject,
                List<SendGridPersonalization> personalizations,
                List<SendGridContent> content,
                Object replyTo,
                List<SendGridAttachment> attachments
        ) {
            this(from, subject, personalizations, content, replyTo, attachments, null);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SendGridAttachment(
            String content,
            String type,
            String filename,
            String disposition,
            @JsonProperty("content_id") String contentId
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SendGridPersonalization(
            List<SendGridAddress> to,
            List<SendGridAddress> cc,
            List<SendGridAddress> bcc,
            Map<String, String> headers
    ) {
        public SendGridPersonalization(List<SendGridAddress> to, List<SendGridAddress> cc, List<SendGridAddress> bcc) {
            this(to, cc, bcc, null);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SendGridAddress(
            String email,
            String name
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SendGridContent(
            String type,
            String value
    ) {
    }
}

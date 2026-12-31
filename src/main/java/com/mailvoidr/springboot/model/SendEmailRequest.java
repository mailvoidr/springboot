package com.mailvoidr.springboot.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public record SendEmailRequest(
        String from,
        @JsonProperty("from_name") String fromName,
        List<String> to,
        String subject,
        String html,
        String text,
        List<String> cc,
        List<String> bcc,
        @JsonProperty("reply_to") String replyTo,
        @JsonProperty("template_id") String templateId,
        @JsonProperty("template_version_id") String templateVersionId,
        Map<String, Object> variables,
        @JsonProperty("track_opens") Boolean trackOpens,
        @JsonProperty("track_clicks") Boolean trackClicks,
        List<Attachment> attachments,
        Map<String, String> headers
) {
    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String from;
        private String fromName;
        private List<String> to;
        private String subject;
        private String html;
        private String text;
        private List<String> cc;
        private List<String> bcc;
        private String replyTo;
        private String templateId;
        private String templateVersionId;
        private Map<String, Object> variables;
        private Boolean trackOpens;
        private Boolean trackClicks;
        private List<Attachment> attachments;
        private Map<String, String> headers;

        public Builder from(String from) {
            this.from = from;
            return this;
        }

        public Builder fromName(String fromName) {
            this.fromName = fromName;
            return this;
        }

        public Builder to(List<String> to) {
            this.to = to;
            return this;
        }

        public Builder subject(String subject) {
            this.subject = subject;
            return this;
        }

        public Builder html(String html) {
            this.html = html;
            return this;
        }

        public Builder text(String text) {
            this.text = text;
            return this;
        }

        public Builder cc(List<String> cc) {
            this.cc = cc;
            return this;
        }

        public Builder bcc(List<String> bcc) {
            this.bcc = bcc;
            return this;
        }

        public Builder replyTo(String replyTo) {
            this.replyTo = replyTo;
            return this;
        }

        public Builder templateId(String templateId) {
            this.templateId = templateId;
            return this;
        }

        public Builder templateVersionId(String templateVersionId) {
            this.templateVersionId = templateVersionId;
            return this;
        }

        public Builder variables(Map<String, Object> variables) {
            this.variables = variables;
            return this;
        }

        public Builder trackOpens(Boolean trackOpens) {
            this.trackOpens = trackOpens;
            return this;
        }

        public Builder trackClicks(Boolean trackClicks) {
            this.trackClicks = trackClicks;
            return this;
        }

        /** Files, up to 10 MB in total. */
        public Builder attachments(List<Attachment> attachments) {
            this.attachments = attachments;
            return this;
        }

        /** Extra headers, such as List-Unsubscribe. Up to 50. */
        public Builder headers(Map<String, String> headers) {
            this.headers = headers;
            return this;
        }

        public SendEmailRequest build() {
            return new SendEmailRequest(
                    from,
                    fromName,
                    to,
                    subject,
                    html,
                    text,
                    cc,
                    bcc,
                    replyTo,
                    templateId,
                    templateVersionId,
                    variables,
                    trackOpens,
                    trackClicks,
                    attachments,
                    headers
            );
        }
    }
}

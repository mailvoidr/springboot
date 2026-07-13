package com.mailvoidr.springboot.adapter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mailvoidr.springboot.model.SendEmailRequest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SendGridEmailAdapterTest {
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void convertsSendGridPayloadFromProductionLog() throws Exception {
        String payload = """
                {
                  "from": {"email": "hello@initsng.com"},
                  "subject": "Your verification code",
                  "personalizations": [{"to": [{"email": "hassan@gmail.com"}]}],
                  "content": [{"type": "text/html", "value": "<p>898351</p>"}]
                }
                """;

        SendGridEmailAdapter.SendGridMailRequest sendGridRequest =
                objectMapper.readValue(payload, SendGridEmailAdapter.SendGridMailRequest.class);

        SendEmailRequest request = SendGridEmailAdapter.toSendEmailRequest(sendGridRequest);

        assertThat(request.from()).isEqualTo("hello@initsng.com");
        assertThat(request.to()).isEqualTo(List.of("hassan@gmail.com"));
        assertThat(request.subject()).isEqualTo("Your verification code");
        assertThat(request.html()).isEqualTo("<p>898351</p>");
    }

    @Test
    void extractsPlainTextContentWhenPresent() {
        SendGridEmailAdapter.SendGridMailRequest sendGridRequest = new SendGridEmailAdapter.SendGridMailRequest(
                new SendGridEmailAdapter.SendGridAddress("hello@example.com", "Acme"),
                "Hello",
                List.of(new SendGridEmailAdapter.SendGridPersonalization(
                        List.of(new SendGridEmailAdapter.SendGridAddress("user@example.com", null)),
                        null,
                        null
                )),
                List.of(
                        new SendGridEmailAdapter.SendGridContent("text/plain", "Plain body"),
                        new SendGridEmailAdapter.SendGridContent("text/html", "<p>HTML body</p>")
                ),
                null
        );

        SendEmailRequest request = SendGridEmailAdapter.toSendEmailRequest(sendGridRequest);

        assertThat(request.from()).isEqualTo("hello@example.com");
        assertThat(request.fromName()).isEqualTo("Acme");
        assertThat(request.text()).isEqualTo("Plain body");
        assertThat(request.html()).isEqualTo("<p>HTML body</p>");
    }
}

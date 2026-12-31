package com.mailvoidr.springboot;

import com.mailvoidr.springboot.exception.MailvoidrException;
import com.mailvoidr.springboot.model.Attachment;
import com.mailvoidr.springboot.model.SendEmailRequest;
import com.mailvoidr.springboot.model.SendEmailResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class MailvoidrClientTest {
    private MailvoidrProperties properties;
    private MockRestServiceServer server;
    private MailvoidrClient client;
    private final List<Long> pauses = new ArrayList<>();

    @BeforeEach
    void setUp() {
        properties = new MailvoidrProperties();
        properties.setApiKey("mailvoidr_test_example_key");
        properties.setBaseUrl("https://api.mailvoidr.test/api/v1");
        properties.setFromAddress("hello@mailvoidr.com");
        properties.setFromName("Mailvoidr");

        RestClient.Builder builder = RestClient.builder()
                .baseUrl("https://api.mailvoidr.test/api/v1")
                .defaultHeader("Authorization", "Bearer mailvoidr_test_example_key")
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE);

        server = MockRestServiceServer.bindTo(builder).build();
        RestClient restClient = builder.build();
        client = new MailvoidrClient(properties, restClient, restClient) {
            @Override
            void pause(long millis) {
                pauses.add(millis);
            }
        };
    }

    @Test
    void sendIncludesHeaders() {
        server.expect(requestTo("https://api.mailvoidr.test/api/v1/mail/send"))
                .andExpect(content().json("""
                        {"headers": {"References": "<1@b.com>"}}
                        """))
                .andRespond(withSuccess("""
                        {"success": true, "id": "e1", "status": "captured"}
                        """, MediaType.APPLICATION_JSON));

        client.send(SendEmailRequest.builder()
                .to(List.of("user@example.com"))
                .subject("Re: Hi")
                .text("Hi")
                .headers(java.util.Map.of("References", "<1@b.com>"))
                .build());

        server.verify();
    }

    @Test
    void sendIncludesAttachments() {
        server.expect(requestTo("https://api.mailvoidr.test/api/v1/mail/send"))
                .andExpect(content().json("""
                        {"attachments": [{"filename": "a.pdf", "content": "AP8="}]}
                        """))
                .andRespond(withSuccess("""
                        {"success": true, "id": "e1", "status": "captured"}
                        """, MediaType.APPLICATION_JSON));

        client.send(SendEmailRequest.builder()
                .to(List.of("user@example.com"))
                .subject("Invoice")
                .text("Hi")
                .attachments(List.of(new Attachment("a.pdf", new byte[]{0, (byte) 255})))
                .build());

        server.verify();
    }

    @Test
    void sendPostsMailvoidrPayloadWithDefaults() {
        server.expect(requestTo("https://api.mailvoidr.test/api/v1/mail/send"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer mailvoidr_test_example_key"))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        {
                          "from": "hello@mailvoidr.com",
                          "from_name": "Mailvoidr",
                          "to": ["user@example.com"],
                          "subject": "Welcome",
                          "html": "<p>Hi</p>"
                        }
                        """))
                .andRespond(withSuccess("""
                        {
                          "success": true,
                          "id": "01K9ZX4T5RD3F8Q2M7W6B1C0HE",
                          "message_id": "<abc@mailvoidr.com>",
                          "status": "captured"
                        }
                        """, MediaType.APPLICATION_JSON));

        SendEmailResponse response = client.send(SendEmailRequest.builder()
                .to(List.of("user@example.com"))
                .subject("Welcome")
                .html("<p>Hi</p>")
                .build());

        assertThat(response.success()).isTrue();
        assertThat(response.id()).isEqualTo("01K9ZX4T5RD3F8Q2M7W6B1C0HE");
        assertThat(response.status()).isEqualTo("captured");
        server.verify();
    }

    @Test
    void getSendFetchesStatusById() {
        server.expect(requestTo("https://api.mailvoidr.test/api/v1/mail/sends/01K9ZX4T5RD3F8Q2M7W6B1C0HE"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", "Bearer mailvoidr_test_example_key"))
                .andRespond(withSuccess("""
                        {
                          "success": true,
                          "id": "01K9ZX4T5RD3F8Q2M7W6B1C0HE",
                          "message_id": "<abc@mailvoidr.com>",
                          "status": "queued",
                          "from": "hello@mailvoidr.com",
                          "to": ["user@example.com"],
                          "subject": "Welcome"
                        }
                        """, MediaType.APPLICATION_JSON));

        assertThat(client.getSend("01K9ZX4T5RD3F8Q2M7W6B1C0HE").status()).isEqualTo("queued");
        server.verify();
    }

    @Test
    void sendSurfacesValidationErrors() {
        server.expect(requestTo("https://api.mailvoidr.test/api/v1/mail/send"))
                .andRespond(withBadRequest().body("""
                        {
                          "success": false,
                          "error": "The from field must be a string.",
                          "errors": {
                            "from": ["The from field must be a string."]
                          }
                        }
                        """).contentType(MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.send(SendEmailRequest.builder()
                .to(List.of("user@example.com"))
                .subject("Welcome")
                .html("<p>Hi</p>")
                .build()))
                .isInstanceOf(MailvoidrException.class)
                .extracting(ex -> ((MailvoidrException) ex).getStatusCode().value())
                .isEqualTo(400);
    }

    @Test
    void constructorRequiresApiKey() {
        properties.setApiKey(" ");

        assertThatThrownBy(() -> new MailvoidrClient(properties))
                .isInstanceOf(MailvoidrException.class)
                .hasMessageContaining("MAILVOIDR_API_KEY");
    }

    private static final String API = "https://api.mailvoidr.test/api/v1";

    private static final SendEmailRequest EMAIL = SendEmailRequest.builder()
            .to(List.of("user@example.com")).subject("Hi").text("Hi").build();

    private void reply(HttpMethod method, String path, String json) {
        server.expect(requestTo(API + path)).andExpect(method(method))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }

    @Test
    void retriesASendWithAnIdempotencyKey() {
        server.expect(requestTo(API + "/mail/send")).andExpect(header("Idempotency-Key", "order-1"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).header("Retry-After", "7"));
        server.expect(requestTo(API + "/mail/send")).andExpect(header("Idempotency-Key", "order-1"))
                .andRespond(withException(new IOException("down")));
        reply(HttpMethod.POST, "/mail/send", "{\"id\": \"x\", \"status\": \"queued\"}");

        assertThat(client.send(EMAIL, "order-1").id()).isEqualTo("x");
        assertThat(pauses.get(0)).isEqualTo(7000);
        assertThat(pauses.get(1)).isBetween(1000L, 1250L);
        server.verify();
    }

    @Test
    void neverRetriesASendWithoutAKey() {
        server.expect(requestTo(API + "/mail/send"))
                .andRespond(withStatus(HttpStatus.BAD_GATEWAY).body("<html>").contentType(MediaType.TEXT_HTML));

        assertThatThrownBy(() -> client.send(EMAIL))
                .hasMessage("Mailvoidr API request failed (HTTP 502).")
                .extracting(ex -> ((MailvoidrException) ex).getStatusCode().value()).isEqualTo(502);
        assertThat(pauses).isEmpty();
    }

    @Test
    void sendsABatch() {
        server.expect(requestTo(API + "/mail/send/batch")).andRespond(withStatus(HttpStatus.CONFLICT));
        server.expect(requestTo(API + "/mail/send/batch")).andExpect(method(HttpMethod.POST))
                .andExpect(header("Idempotency-Key", "b1"))
                .andExpect(content().json("""
                        {"emails": [
                          {"from": "hello@mailvoidr.com", "from_name": "Mailvoidr", "to": ["user@example.com"], "subject": "Hi", "text": "Hi"},
                          {"from": "bad", "from_name": "Mailvoidr", "to": ["user@example.com"]}
                        ]}
                        """))
                .andRespond(withStatus(HttpStatus.ACCEPTED).contentType(MediaType.APPLICATION_JSON).body("""
                        {"success": false, "accepted": 1, "rejected": 1, "results": [
                          {"index": 0, "success": true, "id": "e1", "message_id": null, "status": "queued"},
                          {"index": 1, "success": false, "status_code": 422, "error": "Bad.", "errors": {"from": ["Bad."]}}
                        ], "email_usage": {"used": 3, "limit": null, "remaining": null}}
                        """));

        var bad = SendEmailRequest.builder().from("bad").to(List.of("user@example.com")).build();
        var batch = client.sendBatch(List.of(EMAIL, bad), "b1");

        assertThat(batch.success()).isFalse();
        assertThat(batch.accepted()).isEqualTo(1);
        assertThat(batch.rejected()).isEqualTo(1);
        assertThat(batch.emailUsage().used()).isEqualTo(3);
        assertThat(batch.results().get(0).id()).isEqualTo("e1");
        assertThat(batch.results().get(1).statusCode()).isEqualTo(422);
        assertThat(batch.results().get(1).errors()).isEqualTo(Map.of("from", List.of("Bad.")));
        server.verify();
    }

    @Test
    void explainsARefusedBatch() {
        server.expect(requestTo(API + "/mail/send/batch")).andRespond(withStatus(HttpStatus.PAYMENT_REQUIRED)
                .contentType(MediaType.APPLICATION_JSON).body("""
                        {"success": false, "accepted": 0, "rejected": 1, "results": [
                          {"index": 0, "success": false, "status_code": 402, "error": "Plan limit reached."}
                        ]}
                        """));

        assertThatThrownBy(() -> client.sendBatch(List.of(EMAIL))).hasMessage("Plan limit reached.")
                .extracting(ex -> ((MailvoidrException) ex).getResults().get(0).statusCode()).isEqualTo(402);
    }

    @Test
    void neverRetriesABatchWithoutAKey() {
        server.expect(requestTo(API + "/mail/send/batch")).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertThatThrownBy(() -> client.sendBatch(List.of(EMAIL), " ")).isInstanceOf(MailvoidrException.class);
        assertThat(pauses).isEmpty();
        server.verify();
    }

    @Test
    void usesTheMessageFieldWhenThereIsNoErrorField() {
        server.expect(requestTo(API + "/mail/send")).andRespond(withStatus(HttpStatus.UNPROCESSABLE_ENTITY)
                .body("{\"message\": \"Bad from.\", \"errors\": {\"from\": [\"Bad from.\"]}}")
                .contentType(MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.send(EMAIL)).hasMessage("Bad from.")
                .extracting(ex -> ((MailvoidrException) ex).getErrors()).isEqualTo(Map.of("from", List.of("Bad from.")));
    }

    @Test
    void readsTheSandbox() {
        reply(HttpMethod.GET, "/sandbox/messages?search=a%26b%20c&unread=true",
                "{\"data\": [{\"id\": \"m1\", \"spam_score\": 0}], \"meta\": {\"per_page\": 30, \"next_cursor\": null}}");
        reply(HttpMethod.GET, "/sandbox/messages", "{\"data\": [], \"meta\": {}}");
        reply(HttpMethod.GET, "/sandbox/messages/m1",
                "{\"message\": {\"id\": \"m1\", \"html_body\": \"<p>x</p>\", \"analysis\": null}}");
        reply(HttpMethod.GET, "/sandbox/messages/m1/raw", "{\"raw\": \"From: a@b.com\"}");
        reply(HttpMethod.POST, "/sandbox/messages/mark-all-read", "{\"success\": true, \"count\": 2}");
        reply(HttpMethod.DELETE, "/sandbox/messages", "{\"success\": true, \"count\": 3}");

        assertThat(client.messages("a&b c", true, null).data().get(0).id()).isEqualTo("m1");
        assertThat(client.messages().data()).isEmpty();
        assertThat(client.message("m1").htmlBody()).isEqualTo("<p>x</p>");
        assertThat(client.messageRaw("m1")).isEqualTo("From: a@b.com");
        assertThat(client.markAllMessagesRead()).isEqualTo(2);
        assertThat(client.clearMessages()).isEqualTo(3);
        server.verify();
    }

    @Test
    void managesNewsletters() {
        reply(HttpMethod.POST, "/mail/audiences", "{\"audience\": {\"id\": \"a1\"}, \"message\": \"Audience created.\"}");
        reply(HttpMethod.POST, "/mail/audiences/a1/subscribers", "{\"subscriber\": {\"status\": \"pending\", \"fields\": []}}");
        reply(HttpMethod.POST, "/mail/campaigns", "{\"campaign\": {\"id\": \"c1\"}}");

        assertThat(client.createAudience(Map.of("name", "News"))).containsEntry("id", "a1");
        assertThat(client.addSubscriber("a1", Map.of("email", "j@x.com"))).containsEntry("status", "pending");
        assertThat(client.createCampaign(Map.of("name", "Launch"))).containsEntry("id", "c1");
        server.verify();
    }
}

package com.mailvoidr.springboot;

import com.mailvoidr.springboot.exception.MailvoidrException;
import com.mailvoidr.springboot.model.SendEmailRequest;
import com.mailvoidr.springboot.model.SendEmailResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class MailvoidrClientTest {
    private MailvoidrProperties properties;
    private MockRestServiceServer server;
    private MailvoidrClient client;

    @BeforeEach
    void setUp() {
        properties = new MailvoidrProperties();
        properties.setApiKey("mvdr_test_example_key");
        properties.setBaseUrl("https://api.mailvoidr.test/api/v1");
        properties.setFromAddress("hello@mailvoidr.com");
        properties.setFromName("Mailvoidr");

        RestClient.Builder builder = RestClient.builder()
                .baseUrl("https://api.mailvoidr.test/api/v1")
                .defaultHeader("Authorization", "Bearer mvdr_test_example_key")
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE);

        server = MockRestServiceServer.bindTo(builder).build();
        client = new MailvoidrClient(properties, builder.build());
    }

    @Test
    void sendPostsMailvoidrPayloadWithDefaults() {
        server.expect(requestTo("https://api.mailvoidr.test/api/v1/mail/send"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer mvdr_test_example_key"))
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
                          "id": 42,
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
        assertThat(response.id()).isEqualTo(42L);
        assertThat(response.status()).isEqualTo("captured");
        server.verify();
    }

    @Test
    void getSendFetchesStatusById() {
        server.expect(requestTo("https://api.mailvoidr.test/api/v1/mail/sends/42"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", "Bearer mvdr_test_example_key"))
                .andRespond(withSuccess("""
                        {
                          "success": true,
                          "id": 42,
                          "message_id": "<abc@mailvoidr.com>",
                          "status": "queued",
                          "from": "hello@mailvoidr.com",
                          "to": ["user@example.com"],
                          "subject": "Welcome"
                        }
                        """, MediaType.APPLICATION_JSON));

        assertThat(client.getSend(42L).status()).isEqualTo("queued");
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
}

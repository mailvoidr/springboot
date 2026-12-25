# Mailvoidr Spring Boot SDK

Official Spring Boot starter for the [Mailvoidr](https://mailvoidr.com) transactional email API.

Use this when SMTP port `587` is unavailable — the HTTP API delivers the same way.

## Install

Maven:

```xml
<dependency>
    <groupId>com.mailvoidr</groupId>
    <artifactId>mailvoidr-spring-boot-starter</artifactId>
    <version>0.2.0</version>
</dependency>
```

Gradle: `implementation("com.mailvoidr:mailvoidr-spring-boot-starter:0.2.0")`

It needs Java 17+ and Spring Boot 3.2+.

## Configure

```bash
MAILVOIDR_API_KEY=mailvoidr_live_your_key_here
MAILVOIDR_FROM_ADDRESS=hello@mail.yourdomain.com
MAILVOIDR_FROM_NAME=Acme
```

Use a live key (`mailvoidr_live_...`) to deliver email, or a test key (`mailvoidr_test_...`) to catch it in your sandbox. Older `mvdr_` keys keep working.

Or in `application.yml`:

```yaml
mailvoidr:
  api-key: mailvoidr_live_your_key_here
  from-address: hello@mail.yourdomain.com
  from-name: Acme
```

## Send mail

```java
import com.mailvoidr.springboot.MailvoidrClient;
import com.mailvoidr.springboot.model.SendEmailRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WelcomeService {
    private final MailvoidrClient mailvoidr;

    public WelcomeService(MailvoidrClient mailvoidr) {
        this.mailvoidr = mailvoidr;
    }

    public void sendWelcome(String to) {
        var response = mailvoidr.send(SendEmailRequest.builder()
                .to(List.of(to))
                .subject("Welcome to Acme")
                .html("<h1>Hey there</h1>")
                .trackOpens(true)
                .trackClicks(true)
                .build());

        mailvoidr.getSend(response.id()); // status and recipients, live keys only
    }
}
```

## Send with a template

```java
mailvoidr.send(SendEmailRequest.builder()
        .to(List.of("user@example.com"))
        .templateId("01HXYZ...")
        .variables(Map.of("name", "Riya"))
        .build());
```

## Avoid double sends

With an idempotency key, a retry returns the first result and doesn't send again:

```java
mailvoidr.send(request, "welcome-" + userId);
```

Only reads and sends with a key are retried automatically, after a network error, 429 or 5xx.

## Test in the sandbox

With a test key, every email is caught in your sandbox and never reaches a real inbox:

```java
var page = mailvoidr.messages("Welcome", false, null); // search, unread only, cursor
var message = mailvoidr.message(page.data().get(0).id()); // htmlBody(), textBody(), analysis() ...
String source = mailvoidr.messageRaw(message.id());

mailvoidr.clearMessages();
```

## Audiences and campaigns

These need a live key with the right scopes. They take and return the API's own field names:

```java
var audience = mailvoidr.createAudience(Map.of("name", "Newsletter"));
String audienceId = (String) audience.get("id");

mailvoidr.addSubscriber(audienceId, Map.of("email", "jane@example.com", "first_name", "Jane"));

// Saved as a draft. You send it from the Mailvoidr dashboard.
mailvoidr.createCampaign(Map.of(
        "name", "March update",
        "audience_id", audienceId,
        "from", "news@yourdomain.com",
        "subject", "What we shipped in March",
        "html", "<p>...</p>"));
```

## Migrating from SendGrid

If your service already builds SendGrid v3 payloads, convert them before sending:

```java
import com.mailvoidr.springboot.adapter.SendGridEmailAdapter;

SendEmailRequest request = SendGridEmailAdapter.toSendEmailRequest(sendGridPayload);
mailvoidr.send(request);
```

## Errors

`MailvoidrException` includes the HTTP status and validation `errors` map for `402`, `403`, `422`, and other API failures.

## Upgrading to 0.2

`id()` on `SendEmailResponse` and `EmailSend` is now a `String`, matching the API, and `getSend` takes a `String`. Version 0.1.0 fails on every send because it expects a number, so please upgrade.

## Development

```bash
./mvnw verify
```

See [PUBLISHING.md](./PUBLISHING.md) for Maven Central release steps.

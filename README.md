# Mailvoidr Spring Boot SDK

Official Spring Boot starter for the [Mailvoidr](https://mailvoidr.com) transactional email API.

Use this when SMTP port `587` is unavailable — the HTTP API delivers the same way.

## Install

Maven:

```xml
<dependency>
    <groupId>com.mailvoidr</groupId>
    <artifactId>mailvoidr-spring-boot-starter</artifactId>
    <version>0.4.0</version>
</dependency>
```

Gradle: `implementation("com.mailvoidr:mailvoidr-spring-boot-starter:0.4.0")`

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

## Attachments

```java
byte[] pdf = Files.readAllBytes(Path.of("invoice.pdf"));

mailvoidr.send(SendEmailRequest.builder()
        .to(List.of("jane@example.com"))
        .subject("Your invoice")
        .html("<p>Your invoice is attached.</p>")
        .attachments(List.of(new Attachment("invoice.pdf", pdf)))
        .build());
```

Files can be up to 10 MB in total per email, or per batch. To show a picture inside the HTML, pass a content id as the fourth value, `new Attachment("logo.png", png, "image/png", "logo")`, and use it as the image source: `<img src="cid:logo">`.

## Headers

Add headers of your own, such as `List-Unsubscribe`, or `References` and `In-Reply-To` to keep a reply in its thread:

```java
mailvoidr.send(SendEmailRequest.builder()
        .to(List.of("jane@example.com"))
        .subject("Our news")
        .html("<p>Hello</p>")
        .headers(Map.of("List-Unsubscribe", "<https://yourdomain.com/unsubscribe/42>"))
        .build());
```

Up to 50 per email. Headers Mailvoidr sets itself, such as `From`, `Subject` and `Message-ID`, are refused.

## Avoid double sends

With an idempotency key, a retry returns the first result and doesn't send again:

```java
mailvoidr.send(request, "welcome-" + userId);
```

Only reads and sends with a key are retried automatically, after a network error, 409 (the first attempt is still running), 429 or 5xx.

## Send many emails at once

`sendBatch` sends up to 100 separate emails in one request. Each email is checked on its own, so one bad email doesn't stop the rest:

```java
var batch = mailvoidr.sendBatch(List.of(
        SendEmailRequest.builder().to(List.of("jane@example.com")).subject("Hi Jane").text("Hello").build(),
        SendEmailRequest.builder().to(List.of("sam@example.com")).subject("Hi Sam").text("Hello").build()
), "welcome-batch-1"); // the idempotency key is optional

for (var result : batch.results()) {
    System.out.println(result.index() + " " + (result.success() ? result.id() : result.error()));
}
```

Results come back in the order you sent the emails. If no email was accepted, it throws a `MailvoidrException` with the results in `getResults()`.

A timeout or a lost connection also throws a `MailvoidrException`, and then some emails may already be on their way. Use an idempotency key, and send the same batch again with the same key: emails that went out are not sent twice.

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

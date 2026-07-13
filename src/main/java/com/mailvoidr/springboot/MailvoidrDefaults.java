package com.mailvoidr.springboot;

import java.time.Duration;

public final class MailvoidrDefaults {
    public static final String BASE_URL = "https://api.mailvoidr.com/api/v1";
    public static final String FROM = "hello@mailvoidr.com";
    public static final Duration TIMEOUT = Duration.ofSeconds(30);

    private MailvoidrDefaults() {
    }
}

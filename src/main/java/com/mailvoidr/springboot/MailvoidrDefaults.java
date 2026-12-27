package com.mailvoidr.springboot;

import java.time.Duration;

public final class MailvoidrDefaults {
    public static final String BASE_URL = "https://api.mailvoidr.com/api/v1";
    public static final String FROM = "hello@mailvoidr.com";
    public static final String VERSION = "0.2.0";
    public static final int MAX_RETRIES = 2;
    public static final Duration TIMEOUT = Duration.ofSeconds(30);
    /** A full batch takes longer than a single request. */
    public static final Duration BATCH_TIMEOUT = Duration.ofSeconds(120);

    private MailvoidrDefaults() {
    }
}

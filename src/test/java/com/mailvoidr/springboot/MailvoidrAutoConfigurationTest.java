package com.mailvoidr.springboot;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class MailvoidrAutoConfigurationTest {
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(MailvoidrAutoConfiguration.class))
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class));

    @Test
    void registersClientWhenApiKeyIsConfigured() {
        contextRunner
                .withPropertyValues("mailvoidr.api-key=mailvoidr_test_example_key")
                .run(context -> assertThat(context).hasSingleBean(MailvoidrClient.class));
    }

    @Test
    void doesNotRegisterClientWithoutApiKey() {
        contextRunner.run(context -> assertThat(context).doesNotHaveBean(MailvoidrClient.class));
    }
}

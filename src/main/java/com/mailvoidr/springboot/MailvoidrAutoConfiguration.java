package com.mailvoidr.springboot;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@EnableConfigurationProperties(MailvoidrProperties.class)
public class MailvoidrAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(prefix = "mailvoidr", name = "api-key")
    public MailvoidrClient mailvoidrClient(MailvoidrProperties properties) {
        return new MailvoidrClient(properties);
    }
}

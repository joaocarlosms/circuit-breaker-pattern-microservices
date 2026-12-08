package org.ms.product.config;

import io.github.resilience4j.core.registry.EntryAddedEvent;
import io.github.resilience4j.core.registry.EntryRemovedEvent;
import io.github.resilience4j.core.registry.EntryReplacedEvent;
import io.github.resilience4j.core.registry.RegistryEventConsumer;
import io.github.resilience4j.retry.Retry;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Logs the attempts of every retry of this service: each repetition, and how the call ended. */
@Configuration
public class RetryLoggingConfig {

    private static final Logger log = LoggerFactory.getLogger(RetryLoggingConfig.class);

    @Bean
    RegistryEventConsumer<Retry> retryAttemptLogger() {
        return new RegistryEventConsumer<>() {

            @Override
            public void onEntryAddedEvent(EntryAddedEvent<Retry> event) {
                logAttemptsOf(event.getAddedEntry());
            }

            @Override
            public void onEntryRemovedEvent(EntryRemovedEvent<Retry> event) {
                // nothing to log
            }

            @Override
            public void onEntryReplacedEvent(EntryReplacedEvent<Retry> event) {
                logAttemptsOf(event.getNewEntry());
            }
        };
    }

    private static void logAttemptsOf(Retry retry) {
        retry.getEventPublisher()
                // an attempt failed and another one will be made
                .onRetry(event -> log.info("Retry '{}': attempt {} failed, trying again in {} ms: {}",
                        event.getName(), event.getNumberOfRetryAttempts(), event.getWaitInterval().toMillis(),
                        event.getLastThrowable().getMessage()))
                // the call worked, but only after being repeated
                .onSuccess(event -> log.info("Retry '{}': succeeded on attempt {}",
                        event.getName(), event.getNumberOfRetryAttempts() + 1))
                // every attempt failed
                .onError(event -> log.warn("Retry '{}': gave up after {} attempts: {}",
                        event.getName(), event.getNumberOfRetryAttempts(), event.getLastThrowable().getMessage()));
    }
}

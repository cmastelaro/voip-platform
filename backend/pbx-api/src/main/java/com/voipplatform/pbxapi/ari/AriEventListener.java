package com.voipplatform.pbxapi.ari;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.socket.client.ReactorNettyWebSocketClient;
import reactor.core.Disposable;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.net.URI;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Maintains a long-lived WebSocket connection to Asterisk's ARI event stream.
 *
 * The connection defines the Stasis application: Asterisk only recognises
 * Stasis(voip-platform) while a client is connected under that name. There is
 * no separate registration.
 */
@Component
public class AriEventListener {

    private static final Logger log = LoggerFactory.getLogger(AriEventListener.class);

    private final AriProperties properties;
    private final AriEventHandler handler;
    private final ReactorNettyWebSocketClient client = new ReactorNettyWebSocketClient();
    private final AtomicBoolean shuttingDown = new AtomicBoolean(false);

    private Disposable subscription;

    public AriEventListener(AriProperties properties, AriEventHandler handler) {
        this.properties = properties;
        this.handler = handler;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void connect() {
        URI uri = URI.create(properties.eventsWebSocketUrl());
        log.info("Connecting to ARI events as application '{}'", properties.application());

        subscription = client
                .execute(uri, session -> session
                        .receive()
                        .doOnSubscribe(s -> log.info("ARI event stream connected"))
                        .map(message -> message.getPayloadAsText())
                        .doOnNext(handler::handle)
                        .then())
                // A clean close completes rather than errors, which retryWhen
                // ignores. Convert completion into an error so both paths retry.
                .then(Mono.error(new IllegalStateException("ARI event stream closed")))
                .retryWhen(Retry.backoff(Long.MAX_VALUE, Duration.ofSeconds(2))
                        .maxBackoff(Duration.ofSeconds(30))
                        .doBeforeRetry(signal ->
                                log.warn("ARI event stream lost, reconnecting (attempt {}): {}",
                                        signal.totalRetries() + 1,
                                        signal.failure().getMessage())))
                .doOnError(e -> log.error("ARI event stream failed permanently", e))
                .onErrorResume(e -> Mono.empty())
                .subscribe();
    }

    @PreDestroy
    public void disconnect() {
        shuttingDown.set(true);
        if (subscription != null && !subscription.isDisposed()) {
            log.info("Closing ARI event stream");
            subscription.dispose();
        }
    }
}

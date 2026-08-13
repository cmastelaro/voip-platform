package com.voipplatform.pbxapi.ari;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Receives raw ARI event payloads.
 *
 * Currently logs a summary. Typed events, a call registry and CDR persistence
 * are added here without changing the connection handling.
 */
@Component
public class AriEventHandler {

    private static final Logger log = LoggerFactory.getLogger(AriEventHandler.class);

    private static final Set<String> INTERESTING = Set.of(
            "StasisStart", "StasisEnd",
            "ChannelCreated", "ChannelDestroyed",
            "ChannelStateChange", "ChannelHangupRequest",
            "Dial", "BridgeCreated", "ChannelEnteredBridge", "ChannelLeftBridge"
    );

    private final ObjectMapper mapper;

    public AriEventHandler(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public void handle(String payload) {
        try {
            JsonNode event = mapper.readTree(payload);
            String type = event.path("type").asText("unknown");

            if (!INTERESTING.contains(type)) {
                log.debug("ARI {} (ignored)", type);
                return;
            }

            JsonNode channel = event.path("channel");
            log.info("ARI {} | channel={} id={} caller={} state={}",
                    type,
                    channel.path("name").asText("-"),
                    channel.path("id").asText("-"),
                    channel.path("caller").path("number").asText("-"),
                    channel.path("state").asText("-"));

        } catch (Exception e) {
            log.error("Failed to parse ARI event: {}", payload, e);
        }
    }
}

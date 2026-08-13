package com.voipplatform.pbxapi.ari;

import com.voipplatform.pbxapi.call.ActiveCall;
import com.voipplatform.pbxapi.call.CallRecord;
import com.voipplatform.pbxapi.call.CallRecordRepository;
import com.voipplatform.pbxapi.call.CallRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;

/**
 * Translates ARI events into call registry updates and CDR persistence.
 */
@Component
public class AriEventHandler {

    private static final Logger log = LoggerFactory.getLogger(AriEventHandler.class);

    private final ObjectMapper mapper;
    private final CallRegistry registry;
    private final CallRecordRepository records;

    public AriEventHandler(ObjectMapper mapper, CallRegistry registry, CallRecordRepository records) {
        this.mapper = mapper;
        this.registry = registry;
        this.records = records;
    }

    public void handle(String payload) {
        try {
            JsonNode event = mapper.readTree(payload);
            String type = event.path("type").asText("unknown");
            JsonNode channel = event.path("channel");

            switch (type) {
                case "ChannelCreated"      -> onCreated(channel);
                case "ChannelStateChange"  -> onStateChange(channel);
                case "ChannelDialplan"     -> onDialplan(channel);
                case "ChannelDestroyed"    -> onDestroyed(channel);
                default -> log.debug("ARI {} (not handled)", type);
            }

        } catch (Exception e) {
            // An exception escaping here would terminate the event stream.
            log.error("Failed to handle ARI event: {}", payload, e);
        }
    }

    private void onCreated(JsonNode channel) {
        String id = channel.path("id").asText();
        if (id.isEmpty()) {
            return;
        }
        registry.register(
                id,
                channel.path("name").asText(),
                channel.path("caller").path("number").asText(),
                channel.path("caller").path("name").asText(),
                channel.path("dialplan").path("context").asText(),
                channel.path("state").asText());

        log.info("Call started: {} from {}", id, channel.path("caller").path("number").asText());
    }

    private void onStateChange(JsonNode channel) {
        String id = channel.path("id").asText();
        String state = channel.path("state").asText();
        registry.updateState(id, state);

        if ("Up".equals(state)) {
            log.info("Call answered: {}", id);
        }
    }

    private void onDialplan(JsonNode channel) {
        String id = channel.path("id").asText();
        String exten = channel.path("dialplan").path("exten").asText();
        if (!exten.isEmpty() && !"s".equals(exten)) {
            registry.setDialedExtension(id, exten);
        }
    }

    @Transactional
    protected void onDestroyed(JsonNode channel) {
        String id = channel.path("id").asText();

        registry.remove(id).ifPresent(call -> {
            CallRecord record = CallRecord.from(call, Instant.now());
            records.save(record);
            log.info("Call ended: {} duration={}s billable={}s disposition={}",
                    id, record.getDurationSeconds(), record.getBillableSeconds(),
                    record.getDisposition());
        });
    }
}

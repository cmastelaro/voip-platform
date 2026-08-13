package com.voipplatform.pbxapi.call;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory view of calls currently in progress, keyed by channel ID.
 *
 * State is deliberately not persisted. A backend restart loses the live view;
 * calls themselves are unaffected, since Asterisk owns them, and the registry
 * rebuilds from subsequent events.
 */
@Component
public class CallRegistry {

    private static final Logger log = LoggerFactory.getLogger(CallRegistry.class);

    private final ConcurrentHashMap<String, ActiveCall> calls = new ConcurrentHashMap<>();

    public ActiveCall register(String channelId, String channelName, String callerNumber,
                               String callerName, String context, String state) {
        ActiveCall call = new ActiveCall(
                channelId, channelName, callerNumber, callerName, context, state, Instant.now());
        calls.put(channelId, call);
        log.debug("Registered channel {} ({} active)", channelId, calls.size());
        return call;
    }

    public Optional<ActiveCall> find(String channelId) {
        return Optional.ofNullable(calls.get(channelId));
    }

    public void updateState(String channelId, String state) {
        ActiveCall call = calls.get(channelId);
        if (call == null) {
            return;
        }
        call.setState(state);
        // "Up" is the SIP 200 OK - the moment billing starts.
        if ("Up".equals(state) && !call.wasAnswered()) {
            call.setAnsweredAt(Instant.now());
        }
    }

    public void setDialedExtension(String channelId, String extension) {
        find(channelId).ifPresent(c -> c.setDialedExtension(extension));
    }

    public Optional<ActiveCall> remove(String channelId) {
        ActiveCall call = calls.remove(channelId);
        if (call != null) {
            log.debug("Removed channel {} ({} active)", channelId, calls.size());
        }
        return Optional.ofNullable(call);
    }

    public Collection<ActiveCall> active() {
        return List.copyOf(calls.values());
    }

    public int size() {
        return calls.size();
    }
}

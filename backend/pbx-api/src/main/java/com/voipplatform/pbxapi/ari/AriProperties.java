package com.voipplatform.pbxapi.ari;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Binds the asterisk.ari.* configuration block.
 */
@ConfigurationProperties(prefix = "asterisk.ari")
public record AriProperties(
        String baseUrl,
        String username,
        String password,
        String application
) {

    /**
     * The events WebSocket URL.
     *
     * subscribeAll=true delivers events for all channels, not only those that
     * entered Stasis. That is what allows the control plane to observe calls
     * handled entirely by the dialplan.
     */
    public String eventsWebSocketUrl() {
        String ws = baseUrl.replaceFirst("^http", "ws");
        return ws + "/events"
                + "?api_key=" + username + ":" + password
                + "&app=" + application
                + "&subscribeAll=true";
    }
}

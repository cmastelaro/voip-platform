package com.voipplatform.pbxapi.call;

import java.time.Instant;

/**
 * Live state for one channel. Mutable and held in memory only - a channel's
 * state changes several times per call, and persisting each transition would
 * mean a database write per event for data obsolete moments later.
 */
public class ActiveCall {

    private final String channelId;
    private final String channelName;
    private final String callerNumber;
    private final String callerName;
    private final String context;
    private final Instant startedAt;

    private volatile String dialedExtension;
    private volatile String state;
    private volatile Instant answeredAt;

    public ActiveCall(String channelId, String channelName, String callerNumber,
                      String callerName, String context, String state, Instant startedAt) {
        this.channelId = channelId;
        this.channelName = channelName;
        this.callerNumber = callerNumber;
        this.callerName = callerName;
        this.context = context;
        this.state = state;
        this.startedAt = startedAt;
    }

    public String getChannelId() { return channelId; }
    public String getChannelName() { return channelName; }
    public String getCallerNumber() { return callerNumber; }
    public String getCallerName() { return callerName; }
    public String getContext() { return context; }
    public Instant getStartedAt() { return startedAt; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getDialedExtension() { return dialedExtension; }
    public void setDialedExtension(String dialedExtension) { this.dialedExtension = dialedExtension; }

    public Instant getAnsweredAt() { return answeredAt; }
    public void setAnsweredAt(Instant answeredAt) { this.answeredAt = answeredAt; }

    public boolean wasAnswered() { return answeredAt != null; }
}

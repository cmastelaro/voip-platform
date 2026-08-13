package com.voipplatform.pbxapi.call;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * A completed call. Lives in the control_plane schema, which this application
 * owns - unlike the ps_* tables, which belong to Asterisk.
 */
@Entity
@Table(name = "call_record", schema = "control_plane")
public class CallRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Asterisk's channel unique ID. Also appears in recording filenames. */
    @Column(name = "channel_id", nullable = false, unique = true)
    private String channelId;

    @Column(name = "caller_number")
    private String callerNumber;

    @Column(name = "caller_name")
    private String callerName;

    @Column(name = "dialed_extension")
    private String dialedExtension;

    @Column(name = "context")
    private String context;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "answered_at")
    private Instant answeredAt;

    @Column(name = "ended_at", nullable = false)
    private Instant endedAt;

    /** Create to hangup. */
    @Column(name = "duration_seconds", nullable = false)
    private Integer durationSeconds;

    /** Answer to hangup. This is what telephony bills. */
    @Column(name = "billable_seconds", nullable = false)
    private Integer billableSeconds;

    @Column(name = "disposition", nullable = false)
    @Enumerated(EnumType.STRING)
    private Disposition disposition;

    protected CallRecord() {
    }

    public static CallRecord from(ActiveCall call, Instant endedAt) {
        CallRecord r = new CallRecord();
        r.channelId = call.getChannelId();
        r.callerNumber = call.getCallerNumber();
        r.callerName = call.getCallerName();
        r.dialedExtension = call.getDialedExtension();
        r.context = call.getContext();
        r.startedAt = call.getStartedAt();
        r.answeredAt = call.getAnsweredAt();
        r.endedAt = endedAt;
        r.durationSeconds = (int) (endedAt.getEpochSecond() - call.getStartedAt().getEpochSecond());
        r.billableSeconds = call.wasAnswered()
                ? (int) (endedAt.getEpochSecond() - call.getAnsweredAt().getEpochSecond())
                : 0;
        r.disposition = call.wasAnswered() ? Disposition.ANSWERED : Disposition.NO_ANSWER;
        return r;
    }

    public Long getId() { return id; }
    public String getChannelId() { return channelId; }
    public String getCallerNumber() { return callerNumber; }
    public String getCallerName() { return callerName; }
    public String getDialedExtension() { return dialedExtension; }
    public String getContext() { return context; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getAnsweredAt() { return answeredAt; }
    public Instant getEndedAt() { return endedAt; }
    public Integer getDurationSeconds() { return durationSeconds; }
    public Integer getBillableSeconds() { return billableSeconds; }
    public Disposition getDisposition() { return disposition; }
}

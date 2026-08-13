# 7. Live call state in memory, completed calls persisted

Date: 2026-08-13

## Status

Accepted

## Context

The ARI event stream reports every channel transition. A single short call
produces a dozen or more events. The control plane needs two different things
from them: a live view of calls in progress for the admin portal, and a durable
record of completed calls.

These have opposite characteristics. Live state changes several times per call
and is obsolete within seconds. Completed calls never change and are queried
long afterwards.

## Decision

Two stores.

**Live calls** are held in a `ConcurrentHashMap` keyed by channel ID, updated on
`ChannelCreated`, `ChannelStateChange` and `ChannelDialplan`, and removed on
`ChannelDestroyed`. Nothing is written to the database while a call is in
progress.

**Completed calls** are written to `control_plane.call_record` on
`ChannelDestroyed`.

The CDR table lives in a **`control_plane` schema, not `public`**. The public
schema belongs to Asterisk's Alembic migrations
(see [ADR 0005](0005-control-plane-writes-asterisk-schema.md)); tables this
application owns are separated so the boundary is explicit and an Asterisk
upgrade cannot collide with them.

`channel_id` stores Asterisk's unique ID, which also appears in recording
filenames, so a CDR joins to its audio without additional bookkeeping.

Duration and billable seconds are recorded separately: duration is
create-to-hangup, billable is answer-to-hangup. Telephony bills the latter.

## Consequences

**Positive**

- No database write per channel event. Write volume is one row per completed
  call rather than a dozen per call.
- The live view is served from memory with no query.
- Schema ownership stays legible.

**Negative**

- **A backend restart loses the live view.** Calls themselves are unaffected —
  Asterisk owns them — and the registry rebuilds from subsequent events, but
  calls already in progress are absent until they end. Acceptable for an admin
  view; a billing system would need recovery from Asterisk's channel list on
  startup.
- Live state cannot be shared across backend instances. Horizontal scaling would
  require moving the registry to Redis or similar.
- **Disposition is currently derived from the caller's channel reaching `Up`.**
  Because `VoiceMail()` answers the channel to play a greeting, a call nobody
  picked up can be recorded as `ANSWERED`. Distinguishing "answered by a person"
  from "answered by the system" requires tracking the callee's channel and the
  `Dial` event's `dialstatus`. Asterisk's own CDRs share this ambiguity.

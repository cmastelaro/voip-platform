-- Control-plane-owned tables.
--
-- The public schema belongs to Asterisk's Alembic migrations. Tables the
-- control plane owns live here so the boundary is explicit and an Asterisk
-- upgrade cannot collide with them.

CREATE SCHEMA IF NOT EXISTS control_plane;

CREATE TABLE IF NOT EXISTS control_plane.call_record (
    id                BIGSERIAL PRIMARY KEY,
    channel_id        VARCHAR(64)  NOT NULL,
    linked_id         VARCHAR(64),
    caller_number     VARCHAR(64),
    caller_name       VARCHAR(128),
    dialed_extension  VARCHAR(64),
    context           VARCHAR(64),
    started_at        TIMESTAMPTZ  NOT NULL,
    answered_at       TIMESTAMPTZ,
    ended_at          TIMESTAMPTZ  NOT NULL,
    duration_seconds  INTEGER      NOT NULL,
    billable_seconds  INTEGER      NOT NULL,
    disposition       VARCHAR(32)  NOT NULL,
    CONSTRAINT uq_call_record_channel UNIQUE (channel_id)
);

CREATE INDEX IF NOT EXISTS ix_call_record_started
    ON control_plane.call_record (started_at DESC);

CREATE INDEX IF NOT EXISTS ix_call_record_caller
    ON control_plane.call_record (caller_number);

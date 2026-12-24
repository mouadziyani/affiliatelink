CREATE TABLE affiliate_clicks
(
    id               UUID PRIMARY KEY,
    participation_id BIGINT      NOT NULL REFERENCES affiliate_participations (id),
    campaign_id      BIGINT      NOT NULL,
    ip_hash          VARCHAR(64) NOT NULL,
    billable         BOOLEAN     NOT NULL,
    created_at       TIMESTAMP   NOT NULL
);
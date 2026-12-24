CREATE TABLE affiliate_participations
(
    id           BIGSERIAL PRIMARY KEY,
    publisher_id BIGINT      NOT NULL,
    campaign_id  BIGINT      NOT NULL,
    code         VARCHAR(36) NOT NULL UNIQUE,
    active       BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMP   NOT NULL,

    UNIQUE (publisher_id, campaign_id)
);
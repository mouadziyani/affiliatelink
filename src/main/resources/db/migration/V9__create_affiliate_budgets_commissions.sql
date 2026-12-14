CREATE TABLE affiliate_budgets
(
    campaign_id BIGINT PRIMARY KEY,
    total       NUMERIC(12, 2) NOT NULL,
    engaged     NUMERIC(12, 2) NOT NULL DEFAULT 0,
    CHECK (engaged >= 0 AND engaged <= total)
);

CREATE TABLE affiliate_commissions
(
    id               BIGSERIAL PRIMARY KEY,
    participation_id BIGINT         NOT NULL,
    campaign_id      BIGINT         NOT NULL,
    publisher_id     BIGINT         NOT NULL,
    advertiser_id    BIGINT         NOT NULL,
    conversion_id    BIGINT,
    click_id         UUID,
    amount           NUMERIC(12, 2) NOT NULL,
    status           VARCHAR(20)    NOT NULL,
    reason           VARCHAR(255),
    created_at       TIMESTAMP      NOT NULL
);
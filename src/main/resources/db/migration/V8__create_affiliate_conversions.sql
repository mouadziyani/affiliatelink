CREATE TABLE affiliate_conversions
(
    id               BIGSERIAL PRIMARY KEY,
    click_id         UUID         NOT NULL REFERENCES affiliate_clicks (id),
    participation_id BIGINT       NOT NULL,
    campaign_id      BIGINT       NOT NULL,
    advertiser_id    BIGINT       NOT NULL,
    order_id         VARCHAR(100) NOT NULL,
    type             VARCHAR(10)  NOT NULL,
    created_at       TIMESTAMP    NOT NULL,
    UNIQUE (advertiser_id, order_id)
);
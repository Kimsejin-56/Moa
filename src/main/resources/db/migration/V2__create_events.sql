CREATE TABLE events (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    owner_id   BIGINT       NOT NULL,
    title      VARCHAR(100) NOT NULL,
    capacity   INT          NOT NULL,
    fee_krw    BIGINT       NOT NULL,
    opens_at   DATETIME(6)  NOT NULL,
    closes_at  DATETIME(6)  NOT NULL,
    starts_at  DATETIME(6)  NOT NULL,
    created_at DATETIME(6)  NOT NULL,
    updated_at DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    KEY idx_events_owner_id (owner_id),
    CONSTRAINT fk_events_owner FOREIGN KEY (owner_id) REFERENCES users (id),
    CONSTRAINT ck_events_capacity CHECK (capacity > 0),
    CONSTRAINT ck_events_fee CHECK (fee_krw > 0),
    CONSTRAINT ck_events_period CHECK (closes_at > opens_at)
);

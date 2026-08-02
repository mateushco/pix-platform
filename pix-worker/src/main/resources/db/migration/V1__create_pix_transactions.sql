-- PIX transactions table
CREATE TABLE pix_transactions (
    transaction_id  VARCHAR(100) PRIMARY KEY,
    amount          NUMERIC(19, 2) NOT NULL,
    pix_key         VARCHAR(255) NOT NULL,
    description     VARCHAR(500),
    status          VARCHAR(20) NOT NULL,
    failure_reason  VARCHAR(500),
    created_at      TIMESTAMPTZ NOT NULL,
    updated_at      TIMESTAMPTZ NOT NULL,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_pix_transactions_status ON pix_transactions (status);
CREATE INDEX idx_pix_transactions_created_at ON pix_transactions (created_at);

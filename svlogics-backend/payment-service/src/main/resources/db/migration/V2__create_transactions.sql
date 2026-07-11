-- V2: Transactions
CREATE TABLE IF NOT EXISTS transactions (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id    UUID NOT NULL REFERENCES orders(id),
    gateway_ref VARCHAR(200),
    status      VARCHAR(50) NOT NULL,
    paid_at     TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_transactions_order_id ON transactions(order_id);

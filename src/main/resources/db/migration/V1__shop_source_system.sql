-- The "shop" schema plays the existing e-commerce system that LiveDesk integrates with.
-- LiveDesk never queries these tables for answers: Debezium streams every change out of them (CDC),
-- and LiveDesk keeps its own read models and vector index in the "livedesk" schema.

CREATE TABLE shop.customers
(
    id         BIGINT PRIMARY KEY,
    first_name VARCHAR(80)  NOT NULL,
    last_name  VARCHAR(80)  NOT NULL,
    email      VARCHAR(200) NOT NULL UNIQUE, -- excluded from CDC: PII never leaves the shop database
    phone      VARCHAR(40),                  -- excluded from CDC
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE shop.orders
(
    id                VARCHAR(20) PRIMARY KEY,
    customer_id       BIGINT         NOT NULL REFERENCES shop.customers (id),
    status            VARCHAR(30)    NOT NULL,
    total_amount      NUMERIC(12, 2) NOT NULL,
    currency          CHAR(3)        NOT NULL,
    carrier           VARCHAR(40),
    tracking_number   VARCHAR(60),
    expected_delivery TIMESTAMPTZ,
    delivered_at      TIMESTAMPTZ,
    created_at        TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ    NOT NULL DEFAULT now()
);
CREATE INDEX idx_orders_customer ON shop.orders (customer_id);

CREATE TABLE shop.help_articles
(
    id         BIGSERIAL PRIMARY KEY,
    title      VARCHAR(200) NOT NULL,
    category   VARCHAR(60)  NOT NULL,
    body       TEXT         NOT NULL,
    published  BOOLEAN      NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE shop.support_tickets
(
    id          BIGSERIAL PRIMARY KEY,
    customer_id BIGINT       NOT NULL REFERENCES shop.customers (id),
    subject     VARCHAR(200) NOT NULL,
    body        TEXT         NOT NULL,
    status      VARCHAR(20)  NOT NULL DEFAULT 'OPEN',
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE shop.ticket_replies
(
    id        BIGSERIAL PRIMARY KEY,
    ticket_id BIGINT      NOT NULL REFERENCES shop.support_tickets (id),
    body      TEXT        NOT NULL,
    sent_by   VARCHAR(80) NOT NULL,
    sent_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Demo data -------------------------------------------------------------------------------------------------

INSERT INTO shop.customers (id, first_name, last_name, email, phone)
VALUES (1, 'Sam', 'Patel', 'sam.patel@example.com', '+44 7700 900123'),
       (2, 'Maria', 'Gomez', 'maria.gomez@example.com', '+34 600 123 456'),
       (3, 'Kenji', 'Watanabe', 'kenji.w@example.com', NULL);

INSERT INTO shop.orders (id, customer_id, status, total_amount, currency, carrier, tracking_number,
                         expected_delivery, delivered_at, created_at, updated_at)
VALUES ('ORD-1001', 1, 'PROCESSING', 129.99, 'GBP', NULL, NULL, now() + INTERVAL '5 days', NULL,
        now() - INTERVAL '1 day', now() - INTERVAL '1 day'),
       ('ORD-1002', 1, 'DELIVERED', 54.50, 'GBP', 'Royal Mail', 'RM123456789GB', now() - INTERVAL '10 days',
        now() - INTERVAL '10 days', now() - INTERVAL '14 days', now() - INTERVAL '10 days'),
       ('ORD-1003', 2, 'SHIPPED', 349.00, 'EUR', 'DHL', 'JD014600006281230', now() + INTERVAL '2 days', NULL,
        now() - INTERVAL '3 days', now() - INTERVAL '1 day'),
       ('ORD-1004', 2, 'DELIVERED', 89.90, 'EUR', 'DHL', 'JD014600006281111', now() - INTERVAL '40 days',
        now() - INTERVAL '40 days', now() - INTERVAL '45 days', now() - INTERVAL '40 days'),
       ('ORD-1005', 3, 'CANCELLED', 15.00, 'USD', NULL, NULL, NULL, NULL,
        now() - INTERVAL '6 days', now() - INTERVAL '5 days'),
       ('ORD-1006', 3, 'SHIPPED', 220.00, 'USD', 'UPS', '1Z999AA10123456784', now() + INTERVAL '1 day', NULL,
        now() - INTERVAL '2 days', now() - INTERVAL '1 day');

INSERT INTO shop.help_articles (title, category, body)
VALUES ('Refund policy', 'Refunds',
        'You can request a refund within 30 days of delivery for any item in its original condition.

Refunds go back to the original payment method within 5 business days after we receive the returned item.
Shipping costs are refunded only if the item arrived damaged or we sent the wrong item.

Gift cards, personalised items and opened software are not refundable.'),
       ('How to return an item', 'Returns',
        'Start a return from Your Orders by choosing the order and selecting "Return an item".
Print the prepaid label and drop the parcel at any partner drop-off point within 14 days of starting the return.

Pack the item in its original packaging where possible. We email you when the return is received and checked.'),
       ('Delivery times and tracking', 'Shipping',
        'Standard delivery takes 3 to 5 business days in the UK and EU, and 5 to 8 business days to the US.
Express delivery takes 1 to 2 business days.

Once an order ships you receive the carrier name and a tracking number. Tracking can take up to 24 hours to show the first scan.
If a parcel is more than 5 business days late, contact us and we will open an investigation with the carrier.'),
       ('Cancelling an order', 'Orders',
        'You can cancel an order free of charge while its status is PROCESSING.
Once an order has SHIPPED it can no longer be cancelled, but you can return it after delivery under the refund policy.'),
       ('Damaged or wrong item', 'Returns',
        'If an item arrives damaged or you received the wrong item, tell us within 7 days of delivery and include a photo.
We send a free replacement or a full refund including shipping costs, whichever you prefer.');

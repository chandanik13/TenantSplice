BEGIN;

-- ==========================================
-- INSERT TENANTS
-- ==========================================

INSERT INTO public.tenants
    (tenant_id, tenant_name)
VALUES
(
    'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
    'Sahyadri Goods'
),
(
    'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
    'Deccan Studio'
)
ON CONFLICT DO NOTHING;


-- ==========================================
-- INSERT ORDERS
-- ==========================================

INSERT INTO public.orders
    (tenant_id, order_id, status, currency, total_paise)
VALUES

(
    'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
    '00000000-0000-4000-8000-000000000101',
    'PAID',
    'INR',
    120000
),

(
    'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
    '00000000-0000-4000-8000-000000000102',
    'PAID',
    'INR',
    85000
),

(
    'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
    '00000000-0000-4000-8000-000000000103',
    'PAID',
    'INR',
    15000
),

(
    'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
    '00000000-0000-4000-8000-000000000104',
    'SHIPPED',
    'INR',
    20000
),

(
    'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
    '00000000-0000-4000-8000-000000000101',
    'PAID',
    'INR',
    99900
)

ON CONFLICT DO NOTHING;


-- ==========================================
-- INSERT ORDER ITEMS
-- ==========================================

INSERT INTO public.order_items
    (tenant_id, order_id, item_id,
     sku, quantity, price_paise)
VALUES

-- Tenant A: Order 101

(
    'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
    '00000000-0000-4000-8000-000000000101',
    '10000000-0000-4000-8000-000000000001',
    'KEYBOARD',
    1,
    50000
),

(
    'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
    '00000000-0000-4000-8000-000000000101',
    '10000000-0000-4000-8000-000000000002',
    'MOUSE',
    1,
    30000
),

(
    'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
    '00000000-0000-4000-8000-000000000101',
    '10000000-0000-4000-8000-000000000003',
    'USB-HUB',
    1,
    40000
),

-- Tenant A: Order 102

(
    'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
    '00000000-0000-4000-8000-000000000102',
    '10000000-0000-4000-8000-000000000004',
    'HEADPHONE',
    1,
    50000
),

(
    'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
    '00000000-0000-4000-8000-000000000102',
    '10000000-0000-4000-8000-000000000005',
    'CABLE',
    1,
    15000
),

(
    'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
    '00000000-0000-4000-8000-000000000102',
    '10000000-0000-4000-8000-000000000006',
    'ADAPTER',
    1,
    20000
),

-- Tenant A: Order 103

(
    'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
    '00000000-0000-4000-8000-000000000103',
    '10000000-0000-4000-8000-000000000007',
    'MOUSE-PAD',
    1,
    15000
),

-- Tenant A: Order 104

(
    'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
    '00000000-0000-4000-8000-000000000104',
    '10000000-0000-4000-8000-000000000008',
    'USB-CABLE',
    1,
    20000
),

-- Tenant B: Order 101

(
    'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
    '00000000-0000-4000-8000-000000000101',
    '10000000-0000-4000-8000-000000000009',
    'SPEAKER',
    1,
    99900
)

ON CONFLICT DO NOTHING;

COMMIT;
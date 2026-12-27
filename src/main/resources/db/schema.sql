BEGIN;

-- ==========================================
-- TABLE 1: TENANTS
-- ==========================================

CREATE TABLE IF NOT EXISTS public.tenants (

    tenant_id UUID PRIMARY KEY,

    tenant_name VARCHAR(150) NOT NULL,

    created_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP
);


-- ==========================================
-- TABLE 2: ORDERS
-- ==========================================

CREATE TABLE IF NOT EXISTS public.orders (

    tenant_id UUID NOT NULL,

    order_id UUID NOT NULL,

    status VARCHAR(30) NOT NULL,

    currency VARCHAR(3) NOT NULL
        DEFAULT 'INR',

    total_paise BIGINT NOT NULL,

    created_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (tenant_id, order_id),

    FOREIGN KEY (tenant_id)
        REFERENCES public.tenants(tenant_id),

    CONSTRAINT valid_order_total
        CHECK (total_paise >= 0),

    CONSTRAINT valid_order_status
        CHECK (
            status IN (
                'PENDING',
                'PAID',
                'SHIPPED',
                'DELIVERED',
                'CANCELLED'
            )
        ),

    CONSTRAINT valid_currency
        CHECK (currency = 'INR')
);


-- ==========================================
-- TABLE 3: ORDER ITEMS
-- ==========================================

CREATE TABLE IF NOT EXISTS public.order_items (

    tenant_id UUID NOT NULL,

    order_id UUID NOT NULL,

    item_id UUID NOT NULL,

    sku VARCHAR(100) NOT NULL,

    quantity INTEGER NOT NULL,

    price_paise BIGINT NOT NULL,

    PRIMARY KEY (
        tenant_id,
        order_id,
        item_id
    ),

    FOREIGN KEY (tenant_id, order_id)
        REFERENCES public.orders(
            tenant_id,
            order_id
        ),

    CONSTRAINT valid_quantity
        CHECK (quantity > 0),

    CONSTRAINT valid_item_price
        CHECK (price_paise >= 0)
);


-- ==========================================
-- APPLICATION PERMISSIONS
-- ==========================================

GRANT SELECT ON TABLE public.tenants
TO tenantsplice_app;

GRANT SELECT ON TABLE public.orders
TO tenantsplice_app;

GRANT SELECT ON TABLE public.order_items
TO tenantsplice_app;

COMMIT;
BEGIN;

-- Common function for formatting numeric IDs

CREATE FUNCTION public.code_digits(n BIGINT)
RETURNS TEXT
LANGUAGE SQL
IMMUTABLE
STRICT
AS $$
    SELECT LPAD(
        n::TEXT,
        GREATEST(3, LENGTH(n::TEXT)),
        '0'
    )
$$;

-- Add external order code column

ALTER TABLE public.orders
ADD COLUMN order_code VARCHAR(25);

-- Create order number generator

CREATE SEQUENCE public.order_code_seq
    AS BIGINT
    INCREMENT BY 1
    NO CYCLE
    OWNED BY public.orders.order_code;

-- Generate codes for existing orders

WITH ranked AS (

    SELECT
        tenant_id,
        order_id,

        100 + ROW_NUMBER() OVER (
            PARTITION BY tenant_id
            ORDER BY order_id
        ) AS n

    FROM public.orders
)

UPDATE public.orders o

SET order_code =
    'ORD' || public.code_digits(r.n)

FROM ranked r

WHERE o.tenant_id = r.tenant_id
AND o.order_id = r.order_id;

-- Synchronize sequence with existing records

SELECT setval(
    'public.order_code_seq',

    COALESCE(
        MAX(
            SUBSTR(order_code, 4)::BIGINT
        ),
        100
    )
)
FROM public.orders;

-- Configure automatic code generation

ALTER TABLE public.orders

    ALTER COLUMN order_code
    SET DEFAULT (
        'ORD' ||
        public.code_digits(
            nextval('public.order_code_seq')
        )
    ),

    ALTER COLUMN order_code SET NOT NULL,

    ADD CONSTRAINT unique_tenant_order_code
    UNIQUE (tenant_id, order_code),

    ADD CONSTRAINT valid_order_code
    CHECK (
        order_code ~ '^ORD([0-9]{3}|[1-9][0-9]{3,18})$'
        AND order_code <> 'ORD000'
    );

COMMIT;
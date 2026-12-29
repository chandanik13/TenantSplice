BEGIN;

-- Add external item code column

ALTER TABLE public.order_items
ADD COLUMN item_code VARCHAR(25);

-- Create item number generator

CREATE SEQUENCE public.item_code_seq
    AS BIGINT
    INCREMENT BY 1
    NO CYCLE
    OWNED BY public.order_items.item_code;

-- Generate codes for existing items

WITH ranked AS (

    SELECT
        tenant_id,
        order_id,
        item_id,

        ROW_NUMBER() OVER (
            ORDER BY tenant_id, order_id, item_id
        ) AS n

    FROM public.order_items
)

UPDATE public.order_items i

SET item_code =
    'ITM' || public.code_digits(r.n)

FROM ranked r

WHERE i.tenant_id = r.tenant_id

AND i.order_id = r.order_id

AND i.item_id = r.item_id;

-- Set next sequence number

SELECT setval(
    'public.item_code_seq',
    COUNT(*) + 1,
    FALSE
)
FROM public.order_items;

-- Configure automatic code generation

ALTER TABLE public.order_items

    ALTER COLUMN item_code
    SET DEFAULT (
        'ITM' ||
        public.code_digits(
            nextval('public.item_code_seq')
        )
    ),

    ALTER COLUMN item_code SET NOT NULL,

    ADD CONSTRAINT unique_item_code
    UNIQUE (item_code),

    ADD CONSTRAINT valid_item_code
    CHECK (
        item_code ~ '^ITM([0-9]{3}|[1-9][0-9]{3,18})$'
        AND item_code <> 'ITM000'
    );

COMMIT;
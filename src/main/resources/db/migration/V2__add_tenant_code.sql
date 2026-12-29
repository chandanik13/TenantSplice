BEGIN;

-- Create tenant number generator

CREATE SEQUENCE public.tenant_code_seq
    AS BIGINT
    START WITH 3
    INCREMENT BY 1
    NO CYCLE;

-- Format tenant numbers into readable codes

CREATE FUNCTION public.format_tenant_code(n BIGINT)
RETURNS TEXT
LANGUAGE SQL
IMMUTABLE
STRICT
AS $$
    SELECT 'TNT' ||
           LPAD(
               n::TEXT,
               GREATEST(3, LENGTH(n::TEXT)),
               '0'
           )
$$;

-- Add external tenant code column

ALTER TABLE public.tenants
ADD COLUMN tenant_code VARCHAR(25);

-- Assign codes to existing tenants

UPDATE public.tenants
SET tenant_code =
    CASE tenant_id

        WHEN 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa'
        THEN 'TNT001'

        WHEN 'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb'
        THEN 'TNT002'

        ELSE public.format_tenant_code(
            nextval('public.tenant_code_seq')
        )

    END;

-- Configure automatic generation and constraints

ALTER TABLE public.tenants

    ALTER COLUMN tenant_code
    SET DEFAULT public.format_tenant_code(
        nextval('public.tenant_code_seq')
    ),

    ALTER COLUMN tenant_code SET NOT NULL,

    ADD CONSTRAINT unique_tenant_code
    UNIQUE (tenant_code),

    ADD CONSTRAINT valid_tenant_code
    CHECK (
        tenant_code ~ '^TNT([0-9]{3}|[1-9][0-9]{3,18})$'
        AND tenant_code <> 'TNT000'
    );

-- Associate sequence with the column

ALTER SEQUENCE public.tenant_code_seq
OWNED BY public.tenants.tenant_code;

COMMIT;
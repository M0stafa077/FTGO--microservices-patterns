ALTER TABLE public.orders ADD COLUMN rejection_reason text;

ALTER TABLE public.orders
    ADD CONSTRAINT orders_rejection_reason_check CHECK (
        rejection_reason IS NULL
        OR (
            state = 'REJECTED'
            AND rejection_reason IN ('CONSUMER_NOT_VERIFIED', 'ITEMS_UNAVAILABLE', 'PAYMENT_DECLINED')
        )
    );

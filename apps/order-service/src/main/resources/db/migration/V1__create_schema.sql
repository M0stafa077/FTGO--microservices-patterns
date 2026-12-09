CREATE TABLE public.order_line_items (
    order_id uuid NOT NULL,
    menu_item_id text NOT NULL,
    "position" integer NOT NULL,
    name text NOT NULL,
    price_amount integer NOT NULL,
    price_currency character(3) NOT NULL,
    quantity integer NOT NULL,
    CONSTRAINT order_line_items_price_check CHECK ((price_amount > 0)),
    CONSTRAINT order_line_items_quantity_check CHECK (((quantity >= 1) AND (quantity <= 100)))
);

CREATE TABLE public.orders (
    id uuid NOT NULL,
    consumer_id uuid NOT NULL,
    restaurant_id uuid NOT NULL,
    restaurant_name text NOT NULL,
    state text NOT NULL,
    delivery_street1 text NOT NULL,
    delivery_street2 text,
    delivery_city text NOT NULL,
    delivery_state text NOT NULL,
    delivery_zip text NOT NULL,
    delivery_time timestamp with time zone NOT NULL,
    created_at timestamp with time zone NOT NULL,
    updated_at timestamp with time zone NOT NULL,
    version integer DEFAULT 0 NOT NULL,
    CONSTRAINT orders_state_check CHECK ((state = ANY (ARRAY['APPROVAL_PENDING'::text, 'APPROVED'::text, 'REJECTED'::text, 'CANCEL_PENDING'::text, 'CANCELLED'::text, 'REVISION_PENDING'::text])))
);

CREATE TABLE public.outbox_messages (
    id uuid NOT NULL,
    sequence bigint NOT NULL,
    topic text NOT NULL,
    partition_key text NOT NULL,
    type text NOT NULL,
    headers jsonb NOT NULL,
    payload jsonb NOT NULL,
    created_at timestamp with time zone NOT NULL,
    published_at timestamp with time zone
);

ALTER TABLE public.outbox_messages ALTER COLUMN sequence ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.outbox_messages_sequence_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);

CREATE TABLE public.processed_messages (
    consumer_group text NOT NULL,
    message_id uuid NOT NULL,
    processed_at timestamp with time zone NOT NULL
);

CREATE TABLE public.restaurant_menu_items (
    restaurant_id uuid NOT NULL,
    id text NOT NULL,
    "position" integer NOT NULL,
    name text NOT NULL,
    price_amount integer NOT NULL,
    price_currency character(3) NOT NULL,
    CONSTRAINT restaurant_menu_items_price_check CHECK ((price_amount > 0))
);

CREATE TABLE public.restaurants (
    id uuid NOT NULL,
    name text NOT NULL,
    created_at timestamp with time zone NOT NULL,
    updated_at timestamp with time zone NOT NULL
);

CREATE TABLE public.saga_instances (
    id uuid NOT NULL,
    saga_type text NOT NULL,
    status text NOT NULL,
    current_step integer NOT NULL,
    is_compensating boolean NOT NULL,
    data jsonb NOT NULL,
    awaited_message_id uuid,
    failure_reason text,
    created_at timestamp with time zone NOT NULL,
    updated_at timestamp with time zone NOT NULL,
    version integer NOT NULL,
    CONSTRAINT saga_instances_status_check CHECK ((status = ANY (ARRAY['RUNNING'::text, 'COMPLETED'::text, 'COMPENSATED'::text, 'FAILED'::text])))
);

ALTER TABLE ONLY public.order_line_items
    ADD CONSTRAINT order_line_items_pkey PRIMARY KEY (order_id, menu_item_id);

ALTER TABLE ONLY public.order_line_items
    ADD CONSTRAINT order_line_items_position_key UNIQUE (order_id, "position");

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT orders_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.outbox_messages
    ADD CONSTRAINT outbox_messages_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.processed_messages
    ADD CONSTRAINT processed_messages_pkey PRIMARY KEY (consumer_group, message_id);

ALTER TABLE ONLY public.restaurant_menu_items
    ADD CONSTRAINT restaurant_menu_items_pkey PRIMARY KEY (restaurant_id, id);

ALTER TABLE ONLY public.restaurant_menu_items
    ADD CONSTRAINT restaurant_menu_items_position_key UNIQUE (restaurant_id, "position");

ALTER TABLE ONLY public.restaurants
    ADD CONSTRAINT restaurants_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.saga_instances
    ADD CONSTRAINT saga_instances_pkey PRIMARY KEY (id);

CREATE INDEX orders_consumer_id_idx ON public.orders USING btree (consumer_id);

CREATE INDEX outbox_messages_published_at_idx ON public.outbox_messages USING btree (published_at) WHERE (published_at IS NOT NULL);

CREATE INDEX outbox_messages_unpublished_idx ON public.outbox_messages USING btree (sequence) WHERE (published_at IS NULL);

CREATE INDEX processed_messages_processed_at_idx ON public.processed_messages USING btree (processed_at);

CREATE INDEX saga_instances_status_idx ON public.saga_instances USING btree (status, updated_at);

ALTER TABLE ONLY public.order_line_items
    ADD CONSTRAINT order_line_items_order_id_fkey FOREIGN KEY (order_id) REFERENCES public.orders(id) ON DELETE CASCADE;

ALTER TABLE ONLY public.restaurant_menu_items
    ADD CONSTRAINT restaurant_menu_items_restaurant_id_fkey FOREIGN KEY (restaurant_id) REFERENCES public.restaurants(id) ON DELETE CASCADE;

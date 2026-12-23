CREATE TABLE public.account_events (
    account_id uuid NOT NULL,
    version integer NOT NULL,
    type character varying(100) NOT NULL,
    payload jsonb NOT NULL,
    occurred_at timestamp with time zone NOT NULL,
    CONSTRAINT account_events_version_check CHECK ((version >= 1))
);

ALTER TABLE ONLY public.account_events
    ADD CONSTRAINT account_events_pkey PRIMARY KEY (account_id, version);

-- jOOQ generates no code for the messaging tables, and its in-memory database cannot index a text column.
-- [jooq ignore start]
CREATE TABLE public.outbox_messages (
    id uuid NOT NULL,
    sequence bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    topic text NOT NULL,
    partition_key text NOT NULL,
    type text NOT NULL,
    headers jsonb NOT NULL,
    payload jsonb NOT NULL,
    created_at timestamp with time zone NOT NULL,
    published_at timestamp with time zone
);

CREATE TABLE public.processed_messages (
    consumer_group text NOT NULL,
    message_id uuid NOT NULL,
    processed_at timestamp with time zone NOT NULL
);

ALTER TABLE ONLY public.outbox_messages
    ADD CONSTRAINT outbox_messages_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.processed_messages
    ADD CONSTRAINT processed_messages_pkey PRIMARY KEY (consumer_group, message_id);

CREATE INDEX outbox_messages_published_at_idx ON public.outbox_messages USING btree (published_at) WHERE (published_at IS NOT NULL);

CREATE INDEX outbox_messages_unpublished_idx ON public.outbox_messages USING btree (sequence) WHERE (published_at IS NULL);

CREATE INDEX processed_messages_processed_at_idx ON public.processed_messages USING btree (processed_at);
-- [jooq ignore stop]

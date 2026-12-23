-- [jooq ignore start]
ALTER TABLE public.outbox_messages DROP CONSTRAINT outbox_messages_pkey;

ALTER TABLE public.outbox_messages RENAME COLUMN id TO message_id;

ALTER TABLE public.outbox_messages
    ADD CONSTRAINT outbox_messages_message_id_key UNIQUE (message_id);

ALTER TABLE public.outbox_messages RENAME COLUMN sequence TO id;

ALTER SEQUENCE public.outbox_messages_sequence_seq RENAME TO outbox_messages_id_seq;

ALTER TABLE public.outbox_messages
    ADD CONSTRAINT outbox_messages_pkey PRIMARY KEY (id);
-- [jooq ignore stop]

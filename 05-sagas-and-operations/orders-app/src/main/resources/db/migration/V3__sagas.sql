create table order_sagas (
  id uuid primary key,
  state varchar(12) not null,
  started_at timestamp with time zone not null
);
-- The stock table stays for one release, unread, as the way back. Then drop it.

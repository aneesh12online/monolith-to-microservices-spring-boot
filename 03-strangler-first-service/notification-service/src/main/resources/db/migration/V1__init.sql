create table notifications (
  order_id bigint primary key,
  customer_email varchar(200) not null,
  subject varchar(200) not null,
  body text not null,
  status varchar(10) not null
);

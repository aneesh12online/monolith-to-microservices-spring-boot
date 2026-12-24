-- Modules refer to each other by id only, so the cross-module foreign keys go.
alter table orders drop constraint orders_customer_id_fkey;
alter table order_lines drop constraint order_lines_book_id_fkey;
alter table stock drop constraint stock_book_id_fkey;

-- Lines carry the title as it was when the order was placed.
alter table order_lines add column title varchar(200);
update order_lines l set title = b.title from books b where b.id = l.book_id;
alter table order_lines alter column title set not null;
alter table orders add column customer_email varchar(200);
update orders o set customer_email = c.email from customers c where c.id = o.customer_id;
alter table orders alter column customer_email set not null;

-- A read model owned by reporting, fed by events instead of a four-table join.
create table sales_facts (
  order_id bigint not null,
  title varchar(200) not null,
  customer_name varchar(200) not null,
  quantity int not null,
  revenue numeric(10,2) not null,
  primary key (order_id, title)
);
insert into sales_facts
  select o.id, l.title, c.name, sum(l.quantity), sum(l.quantity * l.unit_price)
  from order_lines l
  join orders o on o.id = l.order_id
  join customers c on c.id = o.customer_id
  group by o.id, l.title, c.name;

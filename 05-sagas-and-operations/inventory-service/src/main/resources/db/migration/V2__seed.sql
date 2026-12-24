-- For running this stage on its own. In a real cutover the rows come from CDC.
insert into stock (book_id, quantity) values (1, 20), (2, 5), (3, 100)
on conflict do nothing;

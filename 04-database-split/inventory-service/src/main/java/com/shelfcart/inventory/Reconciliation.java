package com.shelfcart.inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Compares the old and new stock tables, and can copy the new one back. */
public class Reconciliation {
    public record Mismatch(long bookId, Integer monolith, Integer service) { }

    private final JdbcClient monolith;
    private final JdbcClient service;

    public Reconciliation(JdbcClient monolith, JdbcClient service) {
        this.monolith = monolith;
        this.service = service;
    }

    public List<Mismatch> mismatches() {
        Map<Long, Integer> old = read(monolith);
        Map<Long, Integer> now = read(service);
        var ids = new TreeSet<>(old.keySet());
        ids.addAll(now.keySet());
        var result = new ArrayList<Mismatch>();
        for (Long id : ids) {
            if (!java.util.Objects.equals(old.get(id), now.get(id))) {
                result.add(new Mismatch(id, old.get(id), now.get(id)));
            }
        }
        return result;
    }

    /** The way back: run it with writes stopped, before handing stock to the monolith. */
    public int copyBack() {
        Map<Long, Integer> now = read(service);
        now.forEach((id, quantity) -> monolith.sql("""
                insert into stock (book_id, quantity) values (?, ?)
                on conflict (book_id) do update set quantity = excluded.quantity
                """).params(id, quantity).update());
        return now.size();
    }

    private static Map<Long, Integer> read(JdbcClient jdbc) {
        var rows = new TreeMap<Long, Integer>();
        jdbc.sql("select book_id, quantity from stock").query((rs, n) ->
                rows.put(rs.getLong(1), rs.getInt(2))).list();
        return rows;
    }
}

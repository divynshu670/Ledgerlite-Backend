//outbox/OutboxRepository
package com.ledgerlite.transaction_service.outbox;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@Repository
public class OutboxRepository {
    private final JdbcTemplate jdbc;

    public OutboxRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void insertOutbox(String aggregateType, java.util.UUID aggregateId, String type, String payload) {
        String sql = "INSERT INTO outbox (aggregate_type, aggregate_id, type, payload, published, created_at) VALUES (?, ?, ?, ?, false, now())";
        jdbc.update(sql, aggregateType, aggregateId, type, payload);
    }


    public List<OutboxMessage> fetchUnpublishedBatch(int limit) {
        String sql = """
SELECT id, aggregate_type, aggregate_id, type, payload, published, created_at
FROM outbox
WHERE NOT published
ORDER BY id
LIMIT ?
FOR UPDATE SKIP LOCKED
""";
        return jdbc.query(connection -> {
            var ps = connection.prepareStatement(sql);
            ps.setInt(1, limit);
            return ps;
        }, new OutboxRowMapper());
    }

    public void markPublished(long id) {
        jdbc.update("UPDATE outbox SET published = true WHERE id = ?", id);
    }

    static class OutboxRowMapper implements RowMapper<OutboxMessage> {
        @Override
        public OutboxMessage mapRow(ResultSet rs, int rowNum) throws SQLException {
            OutboxMessage m = new OutboxMessage();
            m.setId(rs.getLong("id"));
            try { m.setAggregateType(rs.getString("aggregate_type")); } catch(Exception e) {}
            try { m.setAggregateId((java.util.UUID)rs.getObject("aggregate_id")); } catch(Exception e) {}
            try { m.setType(rs.getString("type")); } catch(Exception e) {}
            try { m.setPayload(rs.getString("payload")); } catch(Exception e) {}
            m.setPublished(rs.getBoolean("published"));
            try { m.setCreatedAt(rs.getTimestamp("created_at").toInstant()); } catch(Exception e) {}
            return m;
        }
    }
}

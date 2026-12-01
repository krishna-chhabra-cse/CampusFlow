package com.campus.repository;

import com.campus.model.AuditLog;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.List;

/**
 * Repository for System Audit Trail using Spring JdbcTemplate.
 * Demonstrates Topic 11: Explicit JDBC & Parameterized Logging Queries.
 */
@Repository
public class AuditRepository {

    private final JdbcTemplate jdbcTemplate;

    public AuditRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<AuditLog> auditRowMapper = (rs, rowNum) -> {
        AuditLog log = new AuditLog();
        log.setId(rs.getLong("id"));
        log.setAction(rs.getString("action"));
        log.setEntityType(rs.getString("entity_type"));
        log.setEntityId(rs.getString("entity_id"));
        long uid = rs.getLong("user_id");
        if (!rs.wasNull()) log.setUserId(uid);
        log.setUsername(rs.getString("username"));
        log.setIpAddress(rs.getString("ip_address"));
        log.setDetails(rs.getString("details"));
        log.setTimestamp(rs.getTimestamp("timestamp").toLocalDateTime());
        return log;
    };

    public void save(AuditLog log) {
        String sql = "INSERT INTO audit_logs (action, entity_type, entity_id, user_id, username, ip_address, details, timestamp) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        jdbcTemplate.update(sql,
                log.getAction(),
                log.getEntityType(),
                log.getEntityId(),
                log.getUserId(),
                log.getUsername(),
                log.getIpAddress(),
                log.getDetails(),
                Timestamp.valueOf(log.getTimestamp()));
    }

    public List<AuditLog> findAll() {
        String sql = "SELECT id, action, entity_type, entity_id, user_id, username, ip_address, details, timestamp " +
                     "FROM audit_logs ORDER BY timestamp DESC";
        return jdbcTemplate.query(sql, auditRowMapper);
    }

    public List<AuditLog> findRecent(int limit) {
        String sql = "SELECT id, action, entity_type, entity_id, user_id, username, ip_address, details, timestamp " +
                     "FROM audit_logs ORDER BY timestamp DESC LIMIT ?";
        return jdbcTemplate.query(sql, auditRowMapper, limit);
    }
}

package com.campus.repository;

import com.campus.model.Notification;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.List;

@Repository
public class NotificationRepository {

    private final JdbcTemplate jdbcTemplate;

    public NotificationRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<Notification> notificationRowMapper = (rs, rowNum) -> {
        Notification n = new Notification();
        n.setId(rs.getLong("id"));
        n.setUserId(rs.getLong("user_id"));
        n.setTitle(rs.getString("title"));
        n.setMessage(rs.getString("message"));
        n.setRead(rs.getBoolean("is_read"));
        n.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        return n;
    };

    public void save(Notification n) {
        String sql = "INSERT INTO notifications (user_id, title, message, is_read, created_at) " +
                     "VALUES (?, ?, ?, ?, ?)";
        jdbcTemplate.update(sql,
                n.getUserId(),
                n.getTitle(),
                n.getMessage(),
                n.isRead(),
                Timestamp.valueOf(n.getCreatedAt()));
    }

    public List<Notification> findByUserId(Long userId) {
        String sql = "SELECT id, user_id, title, message, is_read, created_at " +
                     "FROM notifications WHERE user_id = ? ORDER BY created_at DESC";
        return jdbcTemplate.query(sql, notificationRowMapper, userId);
    }

    public int markAsRead(Long id) {
        String sql = "UPDATE notifications SET is_read = true WHERE id = ?";
        return jdbcTemplate.update(sql, id);
    }
}

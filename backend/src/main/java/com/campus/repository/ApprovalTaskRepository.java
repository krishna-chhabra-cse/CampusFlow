package com.campus.repository;

import com.campus.model.ApprovalTask;
import com.campus.model.BookingStatus;
import com.campus.model.Role;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for Approval Workflow Tasks using Spring JdbcTemplate.
 * Demonstrates Topic 11: Parameterized SQL & SLA Workflow Persistence.
 */
@Repository
public class ApprovalTaskRepository {

    private final JdbcTemplate jdbcTemplate;

    public ApprovalTaskRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<ApprovalTask> taskRowMapper = (rs, rowNum) -> {
        ApprovalTask task = new ApprovalTask();
        task.setId(rs.getLong("id"));
        task.setBookingId(rs.getLong("booking_id"));
        task.setAssignedRole(Role.valueOf(rs.getString("assigned_role")));
        long assignedUser = rs.getLong("assigned_user_id");
        if (!rs.wasNull()) task.setAssignedUserId(assignedUser);
        long actionUser = rs.getLong("action_by_user_id");
        if (!rs.wasNull()) task.setActionByUserId(actionUser);
        task.setStatus(BookingStatus.valueOf(rs.getString("status")));
        task.setDeadline(rs.getTimestamp("deadline").toLocalDateTime());
        task.setEscalated(rs.getBoolean("is_escalated"));
        Timestamp escTs = rs.getTimestamp("escalated_at");
        if (escTs != null) task.setEscalatedAt(escTs.toLocalDateTime());
        task.setComments(rs.getString("comments"));
        task.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        task.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());

        // Joined fields
        try {
            task.setResourceName(rs.getString("resource_name"));
        } catch (Exception ignored) {}
        try {
            task.setRequesterName(rs.getString("requester_name"));
        } catch (Exception ignored) {}
        try {
            task.setPurpose(rs.getString("purpose"));
        } catch (Exception ignored) {}
        try {
            task.setStartTime(rs.getTimestamp("start_time").toLocalDateTime());
            task.setEndTime(rs.getTimestamp("end_time").toLocalDateTime());
        } catch (Exception ignored) {}

        return task;
    };

    public ApprovalTask save(ApprovalTask task) {
        String sql = "INSERT INTO approval_tasks (booking_id, assigned_role, assigned_user_id, status, deadline, " +
                     "is_escalated, comments, created_at, updated_at) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[]{"id"});
            ps.setLong(1, task.getBookingId());
            ps.setString(2, task.getAssignedRole().name());
            if (task.getAssignedUserId() != null) ps.setLong(3, task.getAssignedUserId());
            else ps.setNull(3, java.sql.Types.BIGINT);
            ps.setString(4, task.getStatus().name());
            ps.setTimestamp(5, Timestamp.valueOf(task.getDeadline()));
            ps.setBoolean(6, task.isEscalated());
            ps.setString(7, task.getComments());
            ps.setTimestamp(8, Timestamp.valueOf(task.getCreatedAt()));
            ps.setTimestamp(9, Timestamp.valueOf(task.getUpdatedAt()));
            return ps;
        }, keyHolder);

        Long generatedId = extractId(keyHolder);
        if (generatedId != null) {
            task.setId(generatedId);
        }
        return task;
    }

    private Long extractId(KeyHolder keyHolder) {
        if (keyHolder.getKeys() != null) {
            for (java.util.Map.Entry<String, Object> entry : keyHolder.getKeys().entrySet()) {
                if (entry.getKey().equalsIgnoreCase("id") || entry.getKey().equalsIgnoreCase("scope_identity()")) {
                    if (entry.getValue() instanceof Number num) {
                        return num.longValue();
                    }
                }
            }
        }
        try {
            if (keyHolder.getKey() != null) {
                return keyHolder.getKey().longValue();
            }
        } catch (Exception ignored) {}
        return null;
    }

    public Optional<ApprovalTask> findById(Long id) {
        String sql = "SELECT a.*, r.name AS resource_name, u.full_name AS requester_name, b.purpose, b.start_time, b.end_time " +
                     "FROM approval_tasks a " +
                     "JOIN bookings b ON a.booking_id = b.id " +
                     "JOIN resources r ON b.resource_id = r.id " +
                     "JOIN users u ON b.user_id = u.id " +
                     "WHERE a.id = ?";
        try {
            return Optional.ofNullable(jdbcTemplate.queryForObject(sql, taskRowMapper, id));
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public Optional<ApprovalTask> findByBookingId(Long bookingId) {
        String sql = "SELECT a.*, r.name AS resource_name, u.full_name AS requester_name, b.purpose, b.start_time, b.end_time " +
                     "FROM approval_tasks a " +
                     "JOIN bookings b ON a.booking_id = b.id " +
                     "JOIN resources r ON b.resource_id = r.id " +
                     "JOIN users u ON b.user_id = u.id " +
                     "WHERE a.booking_id = ?";
        try {
            return Optional.ofNullable(jdbcTemplate.queryForObject(sql, taskRowMapper, bookingId));
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public List<ApprovalTask> findPendingByRole(Role role) {
        String sql = "SELECT a.*, r.name AS resource_name, u.full_name AS requester_name, b.purpose, b.start_time, b.end_time " +
                     "FROM approval_tasks a " +
                     "JOIN bookings b ON a.booking_id = b.id " +
                     "JOIN resources r ON b.resource_id = r.id " +
                     "JOIN users u ON b.user_id = u.id " +
                     "WHERE a.assigned_role = ? AND a.status = 'PENDING' " +
                     "ORDER BY a.deadline ASC";
        return jdbcTemplate.query(sql, taskRowMapper, role.name());
    }

    public List<ApprovalTask> findAllPending() {
        String sql = "SELECT a.*, r.name AS resource_name, u.full_name AS requester_name, b.purpose, b.start_time, b.end_time " +
                     "FROM approval_tasks a " +
                     "JOIN bookings b ON a.booking_id = b.id " +
                     "JOIN resources r ON b.resource_id = r.id " +
                     "JOIN users u ON b.user_id = u.id " +
                     "WHERE a.status = 'PENDING' " +
                     "ORDER BY a.deadline ASC";
        return jdbcTemplate.query(sql, taskRowMapper);
    }

    /**
     * Finds pending tasks whose SLA deadline has breached and have not yet been escalated.
     * Prevents duplicate escalations!
     */
    public List<ApprovalTask> findOverdueUnescalatedTasks(LocalDateTime threshold) {
        String sql = "SELECT a.*, r.name AS resource_name, u.full_name AS requester_name, b.purpose, b.start_time, b.end_time " +
                     "FROM approval_tasks a " +
                     "JOIN bookings b ON a.booking_id = b.id " +
                     "JOIN resources r ON b.resource_id = r.id " +
                     "JOIN users u ON b.user_id = u.id " +
                     "WHERE a.status = 'PENDING' AND a.is_escalated = false AND a.deadline < ? " +
                     "ORDER BY a.deadline ASC";
        return jdbcTemplate.query(sql, taskRowMapper, Timestamp.valueOf(threshold));
    }

    public int updateStatusAndComment(Long id, BookingStatus status, String comments, Long actionByUserId) {
        String sql = "UPDATE approval_tasks SET status = ?, comments = ?, action_by_user_id = ?, updated_at = ? " +
                     "WHERE id = ?";
        return jdbcTemplate.update(sql, status.name(), comments, actionByUserId, Timestamp.valueOf(LocalDateTime.now()), id);
    }

    public int escalateTask(Long id, Role escalatedRole, LocalDateTime newDeadline) {
        String sql = "UPDATE approval_tasks SET assigned_role = ?, is_escalated = true, " +
                     "escalated_at = ?, deadline = ?, updated_at = ? " +
                     "WHERE id = ? AND is_escalated = false";
        LocalDateTime now = LocalDateTime.now();
        return jdbcTemplate.update(sql,
                escalatedRole.name(),
                Timestamp.valueOf(now),
                Timestamp.valueOf(newDeadline),
                Timestamp.valueOf(now),
                id);
    }
}

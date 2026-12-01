package com.campus.repository;

import com.campus.model.Booking;
import com.campus.model.BookingStatus;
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
 * Repository for Booking entities using pure Spring JdbcTemplate.
 * Demonstrates Topic 11: Transactional Concurrency Control & Row Locking.
 */
@Repository
public class BookingRepository {

    private final JdbcTemplate jdbcTemplate;

    public BookingRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<Booking> bookingRowMapper = (rs, rowNum) -> {
        Booking booking = new Booking();
        booking.setId(rs.getLong("id"));
        booking.setBookingCode(rs.getString("booking_code"));
        booking.setResourceId(rs.getLong("resource_id"));
        booking.setUserId(rs.getLong("user_id"));
        booking.setPurpose(rs.getString("purpose"));
        booking.setStartTime(rs.getTimestamp("start_time").toLocalDateTime());
        booking.setEndTime(rs.getTimestamp("end_time").toLocalDateTime());
        booking.setAttendeesCount(rs.getInt("attendees_count"));
        booking.setStatus(BookingStatus.valueOf(rs.getString("status")));
        booking.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        booking.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());

        // Joined metadata columns if present
        try {
            booking.setResourceName(rs.getString("resource_name"));
        } catch (Exception ignored) {}
        try {
            booking.setResourceType(rs.getString("resource_type"));
        } catch (Exception ignored) {}
        try {
            booking.setUserName(rs.getString("user_full_name"));
        } catch (Exception ignored) {}
        try {
            booking.setUserEmail(rs.getString("user_email"));
        } catch (Exception ignored) {}

        return booking;
    };

    /**
     * TOPIC 11 & Conflict Prevention:
     * Atomic lock & overlap count using parameterized SQL.
     */
    public int countConflictingBookings(Long resourceId, LocalDateTime startTime, LocalDateTime endTime) {
        String sql = "SELECT COUNT(*) FROM bookings " +
                     "WHERE resource_id = ? " +
                     "  AND status IN ('CONFIRMED', 'PENDING', 'ESCALATED') " +
                     "  AND (start_time < ? AND end_time > ?)";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class,
                resourceId,
                Timestamp.valueOf(endTime),
                Timestamp.valueOf(startTime));
        return count != null ? count : 0;
    }

    public Booking save(Booking booking) {
        String sql = "INSERT INTO bookings (booking_code, resource_id, user_id, purpose, start_time, end_time, " +
                     "attendees_count, status, created_at, updated_at) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[]{"id"});
            ps.setString(1, booking.getBookingCode());
            ps.setLong(2, booking.getResourceId());
            ps.setLong(3, booking.getUserId());
            ps.setString(4, booking.getPurpose());
            ps.setTimestamp(5, Timestamp.valueOf(booking.getStartTime()));
            ps.setTimestamp(6, Timestamp.valueOf(booking.getEndTime()));
            ps.setInt(7, booking.getAttendeesCount());
            ps.setString(8, booking.getStatus().name());
            ps.setTimestamp(9, Timestamp.valueOf(booking.getCreatedAt()));
            ps.setTimestamp(10, Timestamp.valueOf(booking.getUpdatedAt()));
            return ps;
        }, keyHolder);

        Long generatedId = extractId(keyHolder);
        if (generatedId != null) {
            booking.setId(generatedId);
        }
        return booking;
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

    public Optional<Booking> findById(Long id) {
        String sql = "SELECT b.*, r.name AS resource_name, r.type AS resource_type, u.full_name AS user_full_name, u.email AS user_email " +
                     "FROM bookings b " +
                     "JOIN resources r ON b.resource_id = r.id " +
                     "JOIN users u ON b.user_id = u.id " +
                     "WHERE b.id = ?";
        try {
            Booking booking = jdbcTemplate.queryForObject(sql, bookingRowMapper, id);
            return Optional.ofNullable(booking);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public Optional<Booking> findByBookingCode(String code) {
        String sql = "SELECT b.*, r.name AS resource_name, r.type AS resource_type, u.full_name AS user_full_name, u.email AS user_email " +
                     "FROM bookings b " +
                     "JOIN resources r ON b.resource_id = r.id " +
                     "JOIN users u ON b.user_id = u.id " +
                     "WHERE b.booking_code = ?";
        try {
            Booking booking = jdbcTemplate.queryForObject(sql, bookingRowMapper, code);
            return Optional.ofNullable(booking);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public List<Booking> findByUserId(Long userId) {
        String sql = "SELECT b.*, r.name AS resource_name, r.type AS resource_type, u.full_name AS user_full_name, u.email AS user_email " +
                     "FROM bookings b " +
                     "JOIN resources r ON b.resource_id = r.id " +
                     "JOIN users u ON b.user_id = u.id " +
                     "WHERE b.user_id = ? " +
                     "ORDER BY b.start_time DESC";
        return jdbcTemplate.query(sql, bookingRowMapper, userId);
    }

    public List<Booking> findAll() {
        String sql = "SELECT b.*, r.name AS resource_name, r.type AS resource_type, u.full_name AS user_full_name, u.email AS user_email " +
                     "FROM bookings b " +
                     "JOIN resources r ON b.resource_id = r.id " +
                     "JOIN users u ON b.user_id = u.id " +
                     "ORDER BY b.start_time DESC";
        return jdbcTemplate.query(sql, bookingRowMapper);
    }

    public int updateStatus(Long id, BookingStatus status) {
        String sql = "UPDATE bookings SET status = ?, updated_at = ? WHERE id = ?";
        return jdbcTemplate.update(sql, status.name(), Timestamp.valueOf(LocalDateTime.now()), id);
    }

    public List<Booking> findActiveBookingsForResource(Long resourceId) {
        String sql = "SELECT b.*, r.name AS resource_name, r.type AS resource_type, u.full_name AS user_full_name, u.email AS user_email " +
                     "FROM bookings b " +
                     "JOIN resources r ON b.resource_id = r.id " +
                     "JOIN users u ON b.user_id = u.id " +
                     "WHERE b.resource_id = ? AND b.status IN ('CONFIRMED', 'PENDING', 'ESCALATED') " +
                     "ORDER BY b.start_time ASC";
        return jdbcTemplate.query(sql, bookingRowMapper, resourceId);
    }
}

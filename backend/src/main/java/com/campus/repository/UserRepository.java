package com.campus.repository;

import com.campus.model.Role;
import com.campus.model.User;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

/**
 * Repository for User entities using pure Spring JdbcTemplate.
 * Demonstrates Topic 11: Explicit JDBC with Parameterized SQL.
 */
@Repository
public class UserRepository {

    private final JdbcTemplate jdbcTemplate;

    public UserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<User> userRowMapper = (rs, rowNum) -> {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setUsername(rs.getString("username"));
        user.setPassword(rs.getString("password"));
        user.setFullName(rs.getString("full_name"));
        user.setEmail(rs.getString("email"));
        user.setStudentId(rs.getString("student_id"));
        user.setDepartment(rs.getString("department"));
        user.setYearOfStudy(rs.getString("year_of_study"));
        user.setRole(Role.valueOf(rs.getString("role")));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            user.setCreatedAt(ts.toLocalDateTime());
        }
        return user;
    };

    public Optional<User> findByUsername(String usernameOrEmail) {
        String sql = "SELECT id, username, password, full_name, email, student_id, department, year_of_study, role, created_at " +
                     "FROM users WHERE LOWER(username) = LOWER(?) OR LOWER(email) = LOWER(?)";
        try {
            List<User> users = jdbcTemplate.query(sql, userRowMapper, usernameOrEmail, usernameOrEmail);
            return users.isEmpty() ? Optional.empty() : Optional.of(users.get(0));
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public Optional<User> findById(Long id) {
        String sql = "SELECT id, username, password, full_name, email, student_id, department, year_of_study, role, created_at " +
                     "FROM users WHERE id = ?";
        try {
            User user = jdbcTemplate.queryForObject(sql, userRowMapper, id);
            return Optional.ofNullable(user);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public List<User> findByRole(Role role) {
        String sql = "SELECT id, username, password, full_name, email, student_id, department, year_of_study, role, created_at " +
                     "FROM users WHERE role = ?";
        return jdbcTemplate.query(sql, userRowMapper, role.name());
    }

    public List<User> findAll() {
        String sql = "SELECT id, username, password, full_name, email, student_id, department, year_of_study, role, created_at FROM users";
        return jdbcTemplate.query(sql, userRowMapper);
    }

    public User save(User user) {
        String sql = "INSERT INTO users (username, password, full_name, email, student_id, department, year_of_study, role, created_at) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[]{"id"});
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPassword());
            ps.setString(3, user.getFullName());
            ps.setString(4, user.getEmail());
            ps.setString(5, user.getStudentId());
            ps.setString(6, user.getDepartment());
            ps.setString(7, user.getYearOfStudy());
            ps.setString(8, user.getRole().name());
            ps.setTimestamp(9, Timestamp.valueOf(user.getCreatedAt()));
            return ps;
        }, keyHolder);

        Long generatedId = extractId(keyHolder);
        if (generatedId != null) {
            user.setId(generatedId);
        }
        return user;
    }

    public boolean existsByEmail(String email) {
        String sql = "SELECT COUNT(*) FROM users WHERE LOWER(email) = LOWER(?)";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, email);
        return count != null && count > 0;
    }

    public boolean existsByStudentId(String studentId) {
        String sql = "SELECT COUNT(*) FROM users WHERE student_id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, studentId);
        return count != null && count > 0;
    }

    public Optional<User> findByEmail(String email) {
        String sql = "SELECT id, username, password, full_name, email, student_id, department, year_of_study, role, created_at " +
                     "FROM users WHERE LOWER(email) = LOWER(?)";
        try {
            List<User> users = jdbcTemplate.query(sql, userRowMapper, email);
            return users.isEmpty() ? Optional.empty() : Optional.of(users.get(0));
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public void updatePassword(Long userId, String hashedPassword) {
        jdbcTemplate.update("UPDATE users SET password = ? WHERE id = ?", hashedPassword, userId);
    }

    public void updateProfile(Long userId, String fullName, String department) {
        jdbcTemplate.update("UPDATE users SET full_name = ?, department = ? WHERE id = ?", fullName, department, userId);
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
}

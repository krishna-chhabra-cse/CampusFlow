package com.campus.repository;

import com.campus.model.PasswordResetToken;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

@Repository
public class PasswordResetTokenRepository {

    private final JdbcTemplate jdbcTemplate;

    public PasswordResetTokenRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<PasswordResetToken> rowMapper = (rs, rowNum) -> {
        PasswordResetToken token = new PasswordResetToken();
        token.setId(rs.getLong("id"));
        token.setEmail(rs.getString("email"));
        token.setOtp(rs.getString("otp"));
        token.setExpiryTime(rs.getTimestamp("expiry_time").toLocalDateTime());
        token.setUsed(rs.getBoolean("is_used"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) token.setCreatedAt(ts.toLocalDateTime());
        return token;
    };

    public PasswordResetToken save(PasswordResetToken token) {
        String sql = "INSERT INTO password_reset_tokens (email, otp, expiry_time, is_used) VALUES (?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[]{"id"});
            ps.setString(1, token.getEmail());
            ps.setString(2, token.getOtp());
            ps.setTimestamp(3, Timestamp.valueOf(token.getExpiryTime()));
            ps.setBoolean(4, token.isUsed());
            return ps;
        }, keyHolder);

        if (keyHolder.getKeys() != null) {
            for (java.util.Map.Entry<String, Object> entry : keyHolder.getKeys().entrySet()) {
                if (entry.getKey().equalsIgnoreCase("id") || entry.getKey().equalsIgnoreCase("scope_identity()")) {
                    if (entry.getValue() instanceof Number num) {
                        token.setId(num.longValue());
                    }
                }
            }
        }
        return token;
    }

    public Optional<PasswordResetToken> findLatestValidByEmail(String email) {
        String sql = "SELECT * FROM password_reset_tokens WHERE LOWER(email) = LOWER(?) " +
                     "AND is_used = FALSE AND expiry_time > CURRENT_TIMESTAMP ORDER BY created_at DESC LIMIT 1";
        try {
            List<PasswordResetToken> tokens = jdbcTemplate.query(sql, rowMapper, email);
            return tokens.isEmpty() ? Optional.empty() : Optional.of(tokens.get(0));
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public void markUsed(Long id) {
        jdbcTemplate.update("UPDATE password_reset_tokens SET is_used = TRUE WHERE id = ?", id);
    }
}

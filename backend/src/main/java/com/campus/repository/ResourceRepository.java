package com.campus.repository;

import com.campus.model.*;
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
 * Repository for polymorphic Resource entities using Spring JdbcTemplate.
 * Demonstrates Topic 11: Explicit JDBC, Parameterized Queries, and Pessimistic Row Locking.
 */
@Repository
public class ResourceRepository {

    private final JdbcTemplate jdbcTemplate;

    public ResourceRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<Resource> resourceRowMapper = (rs, rowNum) -> {
        ResourceType type = ResourceType.valueOf(rs.getString("type"));
        Long id = rs.getLong("id");
        String name = rs.getString("name");
        String location = rs.getString("location");
        int capacity = rs.getInt("capacity");
        boolean active = rs.getBoolean("is_active");
        String equipment = rs.getString("equipment_details");
        boolean reqApproval = rs.getBoolean("requires_approval");
        int minSlot = rs.getInt("min_slot_minutes");
        int maxSlot = rs.getInt("max_slot_minutes");
        Timestamp createdAt = rs.getTimestamp("created_at");

        // Polymorphic instantiations of Resource hierarchy
        Resource resource;
        switch (type) {
            case LABORATORY -> {
                Laboratory lab = new Laboratory(id, name, location, capacity, capacity);
                lab.setWorkstationCount(capacity);
                resource = lab;
            }
            case SEMINAR_HALL -> {
                SeminarHall hall = new SeminarHall(id, name, location, capacity, true);
                resource = hall;
            }
            case CLASSROOM -> {
                Classroom room = new Classroom(id, name, location, capacity, true);
                resource = room;
            }
            case GPU_RESOURCE -> {
                GPUResource gpu = new GPUResource(id, name, location, capacity, "NVIDIA DGX Enterprise", 80);
                resource = gpu;
            }
            case FACULTY_SLOT -> {
                FacultySlot slot = new FacultySlot(id, name, location, capacity, name, "Academic Advisory");
                resource = slot;
            }
            default -> throw new IllegalArgumentException("Unknown resource type: " + type);
        }

        resource.setActive(active);
        resource.setEquipmentDetails(equipment);
        resource.setRequiresApproval(reqApproval);
        resource.setMinSlotMinutes(minSlot);
        resource.setMaxSlotMinutes(maxSlot);
        if (createdAt != null) {
            resource.setCreatedAt(createdAt.toLocalDateTime());
        }
        return resource;
    };

    public List<Resource> findAll() {
        String sql = "SELECT id, name, type, location, capacity, is_active, equipment_details, " +
                     "requires_approval, min_slot_minutes, max_slot_minutes, created_at " +
                     "FROM resources ORDER BY id ASC";
        return jdbcTemplate.query(sql, resourceRowMapper);
    }

    public Optional<Resource> findById(Long id) {
        String sql = "SELECT id, name, type, location, capacity, is_active, equipment_details, " +
                     "requires_approval, min_slot_minutes, max_slot_minutes, created_at " +
                     "FROM resources WHERE id = ?";
        try {
            Resource resource = jdbcTemplate.queryForObject(sql, resourceRowMapper, id);
            return Optional.ofNullable(resource);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    /**
     * TOPIC 11 & Conflict Prevention:
     * Acquires an exclusive database row lock using SELECT ... FOR UPDATE within a transaction.
     */
    public Optional<Resource> findByIdForUpdate(Long id) {
        String sql = "SELECT id, name, type, location, capacity, is_active, equipment_details, " +
                     "requires_approval, min_slot_minutes, max_slot_minutes, created_at " +
                     "FROM resources WHERE id = ? FOR UPDATE";
        try {
            Resource resource = jdbcTemplate.queryForObject(sql, resourceRowMapper, id);
            return Optional.ofNullable(resource);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public List<Resource> findByType(ResourceType type) {
        String sql = "SELECT id, name, type, location, capacity, is_active, equipment_details, " +
                     "requires_approval, min_slot_minutes, max_slot_minutes, created_at " +
                     "FROM resources WHERE type = ? AND is_active = true";
        return jdbcTemplate.query(sql, resourceRowMapper, type.name());
    }

    public List<Resource> findByMinCapacity(int minCapacity) {
        String sql = "SELECT id, name, type, location, capacity, is_active, equipment_details, " +
                     "requires_approval, min_slot_minutes, max_slot_minutes, created_at " +
                     "FROM resources WHERE capacity >= ? AND is_active = true";
        return jdbcTemplate.query(sql, resourceRowMapper, minCapacity);
    }

    public Resource save(Resource resource) {
        String sql = "INSERT INTO resources (name, type, location, capacity, is_active, equipment_details, " +
                     "requires_approval, min_slot_minutes, max_slot_minutes, created_at) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[]{"id"});
            ps.setString(1, resource.getName());
            ps.setString(2, resource.getType().name());
            ps.setString(3, resource.getLocation());
            ps.setInt(4, resource.getCapacity());
            ps.setBoolean(5, resource.isActive());
            ps.setString(6, resource.getEquipmentDetails());
            ps.setBoolean(7, resource.requiresApproval());
            ps.setInt(8, resource.getMinSlotMinutes());
            ps.setInt(9, resource.getMaxSlotMinutes());
            ps.setTimestamp(10, Timestamp.valueOf(resource.getCreatedAt() != null ? resource.getCreatedAt() : java.time.LocalDateTime.now()));
            return ps;
        }, keyHolder);

        Long generatedId = extractId(keyHolder);
        if (generatedId != null) {
            resource.setId(generatedId);
        }
        return resource;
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

    public int update(Resource resource) {
        String sql = "UPDATE resources SET name = ?, type = ?, location = ?, capacity = ?, is_active = ?, " +
                     "equipment_details = ?, requires_approval = ?, min_slot_minutes = ?, max_slot_minutes = ? " +
                     "WHERE id = ?";
        return jdbcTemplate.update(sql,
                resource.getName(),
                resource.getType().name(),
                resource.getLocation(),
                resource.getCapacity(),
                resource.isActive(),
                resource.getEquipmentDetails(),
                resource.requiresApproval(),
                resource.getMinSlotMinutes(),
                resource.getMaxSlotMinutes(),
                resource.getId());
    }

    public int delete(Long id) {
        String sql = "DELETE FROM resources WHERE id = ?";
        return jdbcTemplate.update(sql, id);
    }
}

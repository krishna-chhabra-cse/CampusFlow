package com.campus.repository;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.Map;

/**
 * Repository for User Settings & Privacy Preferences.
 */
@Repository
public class UserSettingsRepository {

    private final JdbcTemplate jdbcTemplate;

    public UserSettingsRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Map<String, Object> findByUserId(Long userId) {
        String sql = "SELECT * FROM user_settings WHERE user_id = ?";
        try {
            return jdbcTemplate.queryForMap(sql, userId);
        } catch (EmptyResultDataAccessException e) {
            // Default settings map
            Map<String, Object> defaults = new HashMap<>();
            defaults.put("user_id", userId);
            defaults.put("phone", "");
            defaults.put("show_profile", true);
            defaults.put("show_department", true);
            defaults.put("show_contact", false);
            defaults.put("show_booking_name", true);
            defaults.put("notify_booking_confirm", true);
            defaults.put("notify_approval_updates", true);
            defaults.put("notify_cancellations", true);
            defaults.put("notify_reminders", true);
            defaults.put("notify_availability", false);
            defaults.put("notify_announcements", true);
            defaults.put("notification_channel", "IN_APP");
            defaults.put("appearance_theme", "LIGHT");
            defaults.put("admin_auto_escalation_hours", 24);
            defaults.put("admin_require_approval_all", false);
            return defaults;
        }
    }

    public void saveOrUpdate(Long userId, Map<String, Object> settings) {
        String checkSql = "SELECT COUNT(*) FROM user_settings WHERE user_id = ?";
        Integer count = jdbcTemplate.queryForObject(checkSql, Integer.class, userId);

        String phone = (String) settings.getOrDefault("phone", "");
        boolean showProfile = Boolean.parseBoolean(String.valueOf(settings.getOrDefault("show_profile", true)));
        boolean showDept = Boolean.parseBoolean(String.valueOf(settings.getOrDefault("show_department", true)));
        boolean showContact = Boolean.parseBoolean(String.valueOf(settings.getOrDefault("show_contact", false)));
        boolean showBookingName = Boolean.parseBoolean(String.valueOf(settings.getOrDefault("show_booking_name", true)));

        boolean notifyConfirm = Boolean.parseBoolean(String.valueOf(settings.getOrDefault("notify_booking_confirm", true)));
        boolean notifyAppr = Boolean.parseBoolean(String.valueOf(settings.getOrDefault("notify_approval_updates", true)));
        boolean notifyCancel = Boolean.parseBoolean(String.valueOf(settings.getOrDefault("notify_cancellations", true)));
        boolean notifyRemind = Boolean.parseBoolean(String.valueOf(settings.getOrDefault("notify_reminders", true)));
        boolean notifyAvail = Boolean.parseBoolean(String.valueOf(settings.getOrDefault("notify_availability", false)));
        boolean notifyAnnounce = Boolean.parseBoolean(String.valueOf(settings.getOrDefault("notify_announcements", true)));
        String channel = (String) settings.getOrDefault("notification_channel", "IN_APP");

        String theme = (String) settings.getOrDefault("appearance_theme", "LIGHT");
        int adminHours = Integer.parseInt(String.valueOf(settings.getOrDefault("admin_auto_escalation_hours", 24)));
        boolean adminAppr = Boolean.parseBoolean(String.valueOf(settings.getOrDefault("admin_require_approval_all", false)));

        if (count != null && count > 0) {
            String updateSql = "UPDATE user_settings SET phone = ?, show_profile = ?, show_department = ?, show_contact = ?, " +
                    "show_booking_name = ?, notify_booking_confirm = ?, notify_approval_updates = ?, notify_cancellations = ?, " +
                    "notify_reminders = ?, notify_availability = ?, notify_announcements = ?, notification_channel = ?, " +
                    "appearance_theme = ?, admin_auto_escalation_hours = ?, admin_require_approval_all = ?, updated_at = CURRENT_TIMESTAMP " +
                    "WHERE user_id = ?";
            jdbcTemplate.update(updateSql, phone, showProfile, showDept, showContact, showBookingName,
                    notifyConfirm, notifyAppr, notifyCancel, notifyRemind, notifyAvail, notifyAnnounce, channel,
                    theme, adminHours, adminAppr, userId);
        } else {
            String insertSql = "INSERT INTO user_settings (user_id, phone, show_profile, show_department, show_contact, " +
                    "show_booking_name, notify_booking_confirm, notify_approval_updates, notify_cancellations, " +
                    "notify_reminders, notify_availability, notify_announcements, notification_channel, " +
                    "appearance_theme, admin_auto_escalation_hours, admin_require_approval_all) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            jdbcTemplate.update(insertSql, userId, phone, showProfile, showDept, showContact, showBookingName,
                    notifyConfirm, notifyAppr, notifyCancel, notifyRemind, notifyAvail, notifyAnnounce, channel,
                    theme, adminHours, adminAppr);
        }
    }
}

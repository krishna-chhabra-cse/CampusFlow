package com.campus.client.api;

import com.campus.client.model.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Enterprise HTTP REST Client for JavaFX desktop client.
 * Connects to Spring Boot backend without putting database logic into controllers.
 */
public class ApiClient {

    /** Server root, e.g. https://campusflow.onrender.com. Override with -Dcampus.server=... or env CAMPUS_SERVER. */
    public static final String SERVER_URL = resolveServerUrl();
    private static final String BASE_URL = SERVER_URL + "/api";

    private static String resolveServerUrl() {
        String v = System.getProperty("campus.server", System.getenv("CAMPUS_SERVER"));
        if (v == null || v.isBlank()) v = "http://localhost:8080";
        return v.endsWith("/") ? v.substring(0, v.length() - 1) : v;
    }
    private static ApiClient instance;

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    private ApiClient() {
        this.httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    public static synchronized ApiClient getInstance() {
        if (instance == null) {
            instance = new ApiClient();
        }
        return instance;
    }

    private HttpRequest.Builder authenticatedRequestBuilder(String url) {
        HttpRequest.Builder builder = HttpRequest.newBuilder().uri(URI.create(url));
        String token = UserSession.getInstance().getToken();
        if (token != null && !token.isBlank()) {
            builder.header("Authorization", "Bearer " + token);
        }
        return builder;
    }

    // ==========================================
    // AUTHENTICATION
    // ==========================================

    public boolean login(String username, String password) throws Exception {
        String url = BASE_URL + "/auth/login";
        Map<String, String> body = Map.of("username", username, "password", password);
        String json = objectMapper.writeValueAsString(body);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200) {
            Map<String, Object> map = objectMapper.readValue(response.body(), new TypeReference<>() {});
            String token = (String) map.get("token");
            Long userId = ((Number) map.get("userId")).longValue();
            String user = (String) map.get("username");
            String fullName = (String) map.get("fullName");
            String email = (String) map.get("email");
            String dept = (String) map.get("department");
            String role = (String) map.get("role");

            UserSession.getInstance().init(token, userId, user, fullName, email, dept, role);
            return true;
        } else {
            throw new RuntimeException("Login failed (HTTP " + response.statusCode() + "): " + extractErrorMessage(response.body()));
        }
    }

    public Map<String, Object> signup(Map<String, String> signupData) throws Exception {
        String url = BASE_URL + "/auth/signup";
        String json = objectMapper.writeValueAsString(signupData);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 201 || response.statusCode() == 200) {
            return objectMapper.readValue(response.body(), new TypeReference<Map<String, Object>>() {});
        } else {
            throw new RuntimeException(extractErrorMessage(response.body()));
        }
    }

    public Map<String, Object> forgotPassword(String email) throws Exception {
        String url = BASE_URL + "/auth/forgot-password";
        String json = objectMapper.writeValueAsString(Map.of("email", email));
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200) {
            return objectMapper.readValue(response.body(), new TypeReference<Map<String, Object>>() {});
        } else {
            throw new RuntimeException(extractErrorMessage(response.body()));
        }
    }

    public Map<String, Object> resetPassword(String email, String otp, String newPassword) throws Exception {
        String url = BASE_URL + "/auth/reset-password";
        String json = objectMapper.writeValueAsString(Map.of("email", email, "otp", otp, "newPassword", newPassword));
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200) {
            return objectMapper.readValue(response.body(), new TypeReference<Map<String, Object>>() {});
        } else {
            throw new RuntimeException(extractErrorMessage(response.body()));
        }
    }

    public boolean pollGoogleAuth(String sessionId) throws Exception {
        String url = BASE_URL + "/auth/google/poll?session=" + sessionId;
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200 && response.body() != null && !response.body().isBlank()) {
            Map<String, Object> map = objectMapper.readValue(response.body(), new TypeReference<>() {});
            String token = (String) map.get("token");
            Long userId = ((Number) map.get("userId")).longValue();
            String user = (String) map.get("username");
            String fullName = (String) map.get("fullName");
            String email = (String) map.get("email");
            String dept = (String) map.get("department");
            String role = (String) map.get("role");

            UserSession.getInstance().init(token, userId, user, fullName, email, dept, role);
            return true;
        }
        return false;
    }

    // ==========================================
    // RESOURCE SEARCH & DISCOVERY
    // ==========================================

    public List<ResourceItem> searchResources(String type, String date, String start, String end, Integer minCapacity) throws Exception {
        StringBuilder sb = new StringBuilder(BASE_URL).append("/resources/search?");
        if (type != null && !type.isBlank()) sb.append("type=").append(type).append("&");
        if (date != null && !date.isBlank()) sb.append("date=").append(date).append("&");
        if (start != null && !start.isBlank()) sb.append("start=").append(start).append("&");
        if (end != null && !end.isBlank()) sb.append("end=").append(end).append("&");
        if (minCapacity != null) sb.append("minCapacity=").append(minCapacity).append("&");

        HttpRequest request = authenticatedRequestBuilder(sb.toString())
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200) {
            return objectMapper.readValue(response.body(), new TypeReference<List<ResourceItem>>() {});
        } else {
            throw new RuntimeException("Resource query failed: " + extractErrorMessage(response.body()));
        }
    }

    public List<ResourceItem> getAllResources() throws Exception {
        HttpRequest request = authenticatedRequestBuilder(BASE_URL + "/resources")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200) {
            return objectMapper.readValue(response.body(), new TypeReference<List<ResourceItem>>() {});
        }
        return Collections.emptyList();
    }

    public ResourceItem createResource(Map<String, Object> resourceData) throws Exception {
        String url = BASE_URL + "/resources";
        String json = objectMapper.writeValueAsString(resourceData);
        HttpRequest request = authenticatedRequestBuilder(url)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200 || response.statusCode() == 201) {
            return objectMapper.readValue(response.body(), ResourceItem.class);
        } else {
            throw new RuntimeException("Failed to add resource: " + extractErrorMessage(response.body()));
        }
    }

    public ResourceItem updateResource(Long id, Map<String, Object> resourceData) throws Exception {
        String url = BASE_URL + "/resources/" + id;
        String json = objectMapper.writeValueAsString(resourceData);
        HttpRequest request = authenticatedRequestBuilder(url)
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200) {
            return objectMapper.readValue(response.body(), ResourceItem.class);
        } else {
            throw new RuntimeException("Failed to update resource: " + extractErrorMessage(response.body()));
        }
    }

    public void deleteResource(Long id) throws Exception {
        String url = BASE_URL + "/resources/" + id;
        HttpRequest request = authenticatedRequestBuilder(url)
                .DELETE()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new RuntimeException("Failed to delete resource: " + extractErrorMessage(response.body()));
        }
    }

    // ==========================================
    // BOOKING OPERATIONS
    // ==========================================

    public BookingItem createBooking(Long resourceId, String purpose, String startTime, String endTime, int attendees) throws Exception {
        String url = BASE_URL + "/bookings";
        Map<String, Object> payload = Map.of(
                "resourceId", resourceId,
                "purpose", purpose,
                "startTime", startTime,
                "endTime", endTime,
                "attendeesCount", attendees
        );
        String json = objectMapper.writeValueAsString(payload);

        HttpRequest request = authenticatedRequestBuilder(url)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200) {
            return objectMapper.readValue(response.body(), BookingItem.class);
        } else {
            throw new RuntimeException(extractErrorMessage(response.body()));
        }
    }

    public Map<String, Object> recommendBestFit(String type, int attendees, String startTime, String endTime, boolean highPriority) throws Exception {
        String url = BASE_URL + "/bookings/recommend-best-fit";
        Map<String, Object> payload = new java.util.HashMap<>();
        payload.put("type", (type != null && !type.equalsIgnoreCase("ALL")) ? type : "LABORATORY");
        payload.put("attendeesCount", attendees);
        payload.put("startTime", startTime);
        payload.put("endTime", endTime);
        payload.put("highPriority", highPriority);
        String json = objectMapper.writeValueAsString(payload);

        HttpRequest request = authenticatedRequestBuilder(url)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200) {
            return objectMapper.readValue(response.body(), new TypeReference<Map<String, Object>>() {});
        } else if (response.statusCode() == 204) {
            return Collections.emptyMap();
        } else {
            throw new RuntimeException("Recommendation query failed: " + extractErrorMessage(response.body()));
        }
    }

    public List<BookingItem> getMyBookings() throws Exception {
        HttpRequest request = authenticatedRequestBuilder(BASE_URL + "/bookings/my")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200) {
            return objectMapper.readValue(response.body(), new TypeReference<List<BookingItem>>() {});
        }
        return Collections.emptyList();
    }

    public List<BookingItem> getAllBookings() throws Exception {
        HttpRequest request = authenticatedRequestBuilder(BASE_URL + "/bookings")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200) {
            return objectMapper.readValue(response.body(), new TypeReference<List<BookingItem>>() {});
        }
        return Collections.emptyList();
    }

    public void cancelBooking(Long bookingId) throws Exception {
        HttpRequest request = authenticatedRequestBuilder(BASE_URL + "/bookings/" + bookingId + "/cancel")
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new RuntimeException("Cancel failed: " + extractErrorMessage(response.body()));
        }
    }

    // ==========================================
    // APPROVALS
    // ==========================================

    public List<ApprovalItem> getPendingApprovals() throws Exception {
        HttpRequest request = authenticatedRequestBuilder(BASE_URL + "/approvals/pending")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200) {
            return objectMapper.readValue(response.body(), new TypeReference<List<ApprovalItem>>() {});
        }
        return Collections.emptyList();
    }

    public void processApproval(Long taskId, boolean approve, String comments) throws Exception {
        String url = BASE_URL + "/approvals/" + taskId + "/action";
        Map<String, Object> payload = Map.of(
                "approve", approve,
                "comments", comments != null ? comments : ""
        );
        String json = objectMapper.writeValueAsString(payload);

        HttpRequest request = authenticatedRequestBuilder(url)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new RuntimeException("Approval action failed: " + extractErrorMessage(response.body()));
        }
    }

    // ==========================================
    // AUDIT & REPORTS
    // ==========================================

    public List<AuditItem> getAuditLogs() throws Exception {
        HttpRequest request = authenticatedRequestBuilder(BASE_URL + "/audit")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200) {
            return objectMapper.readValue(response.body(), new TypeReference<List<AuditItem>>() {});
        }
        return Collections.emptyList();
    }

    public Map<String, Object> getAnalytics() throws Exception {
        HttpRequest request = authenticatedRequestBuilder(BASE_URL + "/analytics")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200) {
            return objectMapper.readValue(response.body(), new TypeReference<Map<String, Object>>() {});
        }
        return Collections.emptyMap();
    }

    public List<NotificationItem> getNotifications() throws Exception {
        HttpRequest request = authenticatedRequestBuilder(BASE_URL + "/notifications")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200) {
            return objectMapper.readValue(response.body(), new TypeReference<List<NotificationItem>>() {});
        }
        return Collections.emptyList();
    }

    public Map<String, Object> saveReportSnapshot() throws Exception {
        HttpRequest request = authenticatedRequestBuilder(BASE_URL + "/reports/snapshots/save")
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200) {
            return objectMapper.readValue(response.body(), new TypeReference<Map<String, Object>>() {});
        } else {
            throw new RuntimeException("Failed to save snapshot: " + extractErrorMessage(response.body()));
        }
    }

    // ==========================================
    // USER PROFILE & SETTINGS
    // ==========================================

    public Map<String, Object> getUserProfile() throws Exception {
        HttpRequest request = authenticatedRequestBuilder(BASE_URL + "/users/me")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200) {
            return objectMapper.readValue(response.body(), new TypeReference<Map<String, Object>>() {});
        } else {
            throw new RuntimeException("Failed to load profile: " + extractErrorMessage(response.body()));
        }
    }

    public Map<String, Object> updateProfile(String fullName, String department, String phone) throws Exception {
        String url = BASE_URL + "/users/profile";
        Map<String, String> payload = Map.of(
                "fullName", fullName,
                "department", department,
                "phone", phone != null ? phone : ""
        );
        String json = objectMapper.writeValueAsString(payload);

        HttpRequest request = authenticatedRequestBuilder(url)
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200) {
            // Also update local UserSession in-memory
            UserSession.getInstance().setFullName(fullName);
            UserSession.getInstance().setDepartment(department);
            return objectMapper.readValue(response.body(), new TypeReference<Map<String, Object>>() {});
        } else {
            throw new RuntimeException(extractErrorMessage(response.body()));
        }
    }

    public void changePassword(String currentPassword, String newPassword) throws Exception {
        String url = BASE_URL + "/users/change-password";
        Map<String, String> payload = Map.of(
                "currentPassword", currentPassword,
                "newPassword", newPassword
        );
        String json = objectMapper.writeValueAsString(payload);

        HttpRequest request = authenticatedRequestBuilder(url)
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new RuntimeException(extractErrorMessage(response.body()));
        }
    }

    public void updateSettings(Map<String, Object> settings) throws Exception {
        String url = BASE_URL + "/users/settings";
        String json = objectMapper.writeValueAsString(settings);

        HttpRequest request = authenticatedRequestBuilder(url)
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new RuntimeException("Failed to save preferences: " + extractErrorMessage(response.body()));
        }
    }

    public Map<String, Object> getSettings() throws Exception {
        HttpRequest request = authenticatedRequestBuilder(BASE_URL + "/users/settings")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200) {
            return objectMapper.readValue(response.body(), new TypeReference<Map<String, Object>>() {});
        }
        return Collections.emptyMap();
    }

    private String extractErrorMessage(String body) {
        try {
            Map<String, Object> map = objectMapper.readValue(body, new TypeReference<>() {});
            if (map.containsKey("message")) return (String) map.get("message");
            if (map.containsKey("error")) return (String) map.get("error");
        } catch (Exception ignored) {}
        return body != null && !body.isBlank() ? body : "Unknown Server Error";
    }
}

package com.campus.client.model;

public class UserSession {
    private static UserSession instance;

    private String token;
    private Long userId;
    private String username;
    private String fullName;
    private String email;
    private String department;
    private String role;

    private UserSession() {}

    public static synchronized UserSession getInstance() {
        if (instance == null) {
            instance = new UserSession();
        }
        return instance;
    }

    public void init(String token, Long userId, String username, String fullName, String email, String department, String role) {
        this.token = token;
        this.userId = userId;
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.department = department;
        this.role = role;
    }

    public void clear() {
        this.token = null;
        this.userId = null;
        this.username = null;
        this.fullName = null;
        this.email = null;
        this.department = null;
        this.role = null;
    }

    public boolean isLoggedIn() { return token != null && !token.isBlank(); }
    public String getToken() { return token; }
    public Long getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getRole() { return role; }
}

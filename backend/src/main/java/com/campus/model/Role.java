package com.campus.model;

public enum Role {
    STUDENT,
    COORDINATOR,
    FACULTY,
    HOD,
    ADMIN;

    public static Role fromString(String roleStr) {
        if (roleStr == null) return null;
        return Role.valueOf(roleStr.trim().toUpperCase());
    }
}

package model;

public enum EmploymentStatus {
    ACTIVE,
    INACTIVE;

    public static EmploymentStatus fromString(String value) {
        return EmploymentStatus.valueOf(value.trim().toUpperCase());
    }
}

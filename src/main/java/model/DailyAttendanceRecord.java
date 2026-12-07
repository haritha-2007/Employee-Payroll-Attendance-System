package model;

import java.time.LocalDate;
import java.util.Objects;

public final class DailyAttendanceRecord {
    private final String employeeId;
    private final LocalDate date;
    private final AttendanceStatus status;

    public DailyAttendanceRecord(String employeeId, LocalDate date, AttendanceStatus status) {
        if (employeeId == null || employeeId.trim().isEmpty()) {
            throw new IllegalArgumentException("Employee ID is required.");
        }
        this.employeeId = employeeId.trim();
        this.date = Objects.requireNonNull(date, "Attendance date is required.");
        this.status = Objects.requireNonNull(status, "Attendance status is required.");
    }

    public String getEmployeeId() {
        return employeeId;
    }

    public LocalDate getDate() {
        return date;
    }

    public AttendanceStatus getStatus() {
        return status;
    }
}

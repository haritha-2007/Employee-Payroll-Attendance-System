package model;

import java.time.YearMonth;
import java.util.Objects;

public final class AttendanceRecord {
    private final String employeeId;
    private final YearMonth month;
    private final int presentDays;
    private final int absentDays;

    public AttendanceRecord(String employeeId, YearMonth month, int presentDays, int absentDays) {
        this.employeeId = requireText(employeeId, "Employee ID");
        this.month = Objects.requireNonNull(month, "Month is required");
        if (presentDays < 0 || absentDays < 0) {
            throw new IllegalArgumentException("Attendance days cannot be negative.");
        }
        if (presentDays + absentDays > month.lengthOfMonth()) {
            throw new IllegalArgumentException(
                    "Present and absent days cannot exceed " + month.lengthOfMonth()
                            + " days for " + month + ".");
        }
        this.presentDays = presentDays;
        this.absentDays = absentDays;
    }

    private static String requireText(String value, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return value.trim();
    }

    public String getEmployeeId() {
        return employeeId;
    }

    public YearMonth getMonth() {
        return month;
    }

    public int getPresentDays() {
        return presentDays;
    }

    public int getAbsentDays() {
        return absentDays;
    }
}

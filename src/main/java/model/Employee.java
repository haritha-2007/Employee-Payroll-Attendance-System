package model;

import java.math.BigDecimal;
import java.util.Objects;

public abstract class Employee {
    private final String id;
    private String name;
    private String department;
    private String designation;
    private EmploymentStatus status;

    protected Employee(
            String id, String name, String department, String designation, EmploymentStatus status) {
        this.id = requireText(id, "Employee ID");
        setName(name);
        setDepartment(department);
        setDesignation(designation);
        setStatus(status);
    }

    private static String requireText(String value, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return value.trim();
    }

    protected static BigDecimal requireNonNegative(BigDecimal value, String label) {
        Objects.requireNonNull(value, label + " is required.");
        if (value.signum() < 0) {
            throw new IllegalArgumentException(label + " cannot be negative.");
        }
        return value;
    }

    public abstract BigDecimal calculateGrossSalary(AttendanceRecord attendance);

    public abstract BigDecimal getDailyBasePay(int standardWorkingDays);

    public abstract String getEmploymentType();

    public abstract BigDecimal getMonthlySalary();

    public abstract BigDecimal getHourlyRate();

    public abstract BigDecimal getHoursPerDay();

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = requireText(name, "Employee name");
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = requireText(department, "Department");
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = requireText(designation, "Designation");
    }

    public EmploymentStatus getStatus() {
        return status;
    }

    public void setStatus(EmploymentStatus status) {
        this.status = Objects.requireNonNull(status, "Employment status is required.");
    }
}

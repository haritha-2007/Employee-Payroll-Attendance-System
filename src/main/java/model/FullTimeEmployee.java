package model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class FullTimeEmployee extends Employee {
    private BigDecimal monthlySalary;

    public FullTimeEmployee(
            String id, String name, String department, String designation,
            EmploymentStatus status, BigDecimal monthlySalary) {
        super(id, name, department, designation, status);
        setMonthlySalary(monthlySalary);
    }

    @Override
    public BigDecimal calculateGrossSalary(AttendanceRecord attendance) {
        return monthlySalary;
    }

    @Override
    public BigDecimal getDailyBasePay(int standardWorkingDays) {
        if (standardWorkingDays <= 0) {
            throw new IllegalArgumentException("Standard working days must be positive.");
        }
        return monthlySalary.divide(BigDecimal.valueOf(standardWorkingDays), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal getMonthlySalary() {
        return monthlySalary;
    }

    public void setMonthlySalary(BigDecimal monthlySalary) {
        this.monthlySalary = requireNonNegative(monthlySalary, "Monthly salary");
    }

    @Override
    public String getEmploymentType() {
        return "FULL_TIME";
    }

    @Override
    public BigDecimal getHourlyRate() {
        return null;
    }

    @Override
    public BigDecimal getHoursPerDay() {
        return null;
    }
}

package model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class HourlyEmployee extends Employee {
    private BigDecimal hourlyRate;
    private BigDecimal hoursPerDay;

    public HourlyEmployee(
            String id, String name, String department, String designation,
            EmploymentStatus status, BigDecimal hourlyRate, BigDecimal hoursPerDay) {
        super(id, name, department, designation, status);
        setHourlyRate(hourlyRate);
        setHoursPerDay(hoursPerDay);
    }

    @Override
    public BigDecimal calculateGrossSalary(AttendanceRecord attendance) {
        if (attendance == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return hourlyRate.multiply(hoursPerDay)
                .multiply(BigDecimal.valueOf(attendance.getPresentDays()))
                .setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal getDailyBasePay(int standardWorkingDays) {
        return hourlyRate.multiply(hoursPerDay).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal getMonthlySalary() {
        return null;
    }

    @Override
    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    public void setHourlyRate(BigDecimal hourlyRate) {
        this.hourlyRate = requireNonNegative(hourlyRate, "Hourly rate");
    }

    @Override
    public BigDecimal getHoursPerDay() {
        return hoursPerDay;
    }

    public void setHoursPerDay(BigDecimal hoursPerDay) {
        this.hoursPerDay = requireNonNegative(hoursPerDay, "Hours per day");
    }

    @Override
    public String getEmploymentType() {
        return "HOURLY";
    }
}

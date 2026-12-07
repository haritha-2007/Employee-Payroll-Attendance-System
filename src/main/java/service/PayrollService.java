package service;

import model.AttendanceRecord;
import model.Employee;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public final class PayrollService {
    private final BigDecimal taxRate;
    private final BigDecimal absencePenaltyRate;
    private final int standardWorkingDays;

    public PayrollService(BigDecimal taxRate, BigDecimal absencePenaltyRate, int standardWorkingDays) {
        this.taxRate = requireRate(taxRate, "Tax rate");
        this.absencePenaltyRate = requireRate(absencePenaltyRate, "Absence penalty rate");
        if (standardWorkingDays <= 0) {
            throw new IllegalArgumentException("Standard working days must be positive.");
        }
        this.standardWorkingDays = standardWorkingDays;
    }

    public SalaryBreakdown calculate(Employee employee, AttendanceRecord attendance) {
        Objects.requireNonNull(employee, "Employee is required.");
        BigDecimal gross = money(employee.calculateGrossSalary(attendance));
        BigDecimal tax = money(gross.multiply(taxRate));
        int absentDays = attendance == null ? 0 : attendance.getAbsentDays();
        BigDecimal penalty = money(employee.getDailyBasePay(standardWorkingDays)
                .multiply(BigDecimal.valueOf(absentDays))
                .multiply(absencePenaltyRate));
        BigDecimal maximumPenalty = gross.subtract(tax).max(BigDecimal.ZERO);
        if (penalty.compareTo(maximumPenalty) > 0) {
            penalty = maximumPenalty;
        }
        BigDecimal net = gross.subtract(tax).subtract(penalty);
        return new SalaryBreakdown(gross, tax, penalty, net);
    }

    private static BigDecimal requireRate(BigDecimal rate, String label) {
        Objects.requireNonNull(rate, label + " is required.");
        if (rate.signum() < 0 || rate.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException(label + " must be between 0 and 1.");
        }
        return rate;
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public record SalaryBreakdown(
            BigDecimal grossSalary, BigDecimal taxDeduction,
            BigDecimal attendancePenalty, BigDecimal netSalary) {
    }
}

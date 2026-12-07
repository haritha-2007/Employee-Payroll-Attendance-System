import model.AttendanceRecord;
import model.AttendanceStatus;
import model.DailyAttendanceRecord;
import model.Employee;
import model.EmploymentStatus;
import model.FullTimeEmployee;
import model.HourlyEmployee;
import repository.CsvAttendanceRepository;
import repository.CsvDailyAttendanceRepository;
import repository.CsvEmployeeRepository;
import service.AttendanceService;
import service.EmployeeService;
import service.PayrollService;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.time.LocalDate;
import java.util.List;

public final class PayrollSystemTests {
    private static int assertions;

    public static void main(String[] args) throws Exception {
        testPayrollAndAttendance();
        testDailyAttendance();
        testSearchAndFilters();
        testValidation();
        testCsvPersistence();
        System.out.println("All " + assertions + " checks passed.");
    }

    private static void testDailyAttendance() {
        Employee employee = new FullTimeEmployee("D1", "Daily", "Engineering", "Developer",
                EmploymentStatus.ACTIVE, new BigDecimal("2200"));
        EmployeeService employeeService = new EmployeeService(List.of(employee));
        AttendanceService attendanceService = new AttendanceService(employeeService, List.of());
        LocalDate presentDate = LocalDate.of(2026, 11, 2);
        LocalDate absentDate = LocalDate.of(2026, 11, 3);
        attendanceService.recordDailyAttendance(
                new DailyAttendanceRecord("D1", presentDate, AttendanceStatus.PRESENT));
        attendanceService.recordDailyAttendance(
                new DailyAttendanceRecord("D1", absentDate, AttendanceStatus.ABSENT));
        AttendanceRecord monthly = attendanceService.find("D1", YearMonth.of(2026, 11)).orElseThrow();
        equal(1, monthly.getPresentDays(), "Daily attendance updates monthly present total");
        equal(1, monthly.getAbsentDays(), "Daily attendance updates monthly absent total");
        check(attendanceService.getAllDailyRecords().size() == 2, "Daily records available for the UI");
        expectInvalid(() -> attendanceService.recordDailyAttendance(
                new DailyAttendanceRecord("D1", presentDate, AttendanceStatus.ABSENT)),
                "Duplicate employee/date attendance rejected");

        PayrollService.SalaryBreakdown result = new PayrollService(
                new BigDecimal("0.10"), new BigDecimal("0.10"), 22).calculate(employee, monthly);
        equal("10.00", result.attendancePenalty().toPlainString(), "Daily attendance drives payroll penalty");

        attendanceService.removeAttendanceForEmployee("D1");
        check(attendanceService.getAllDailyRecords().isEmpty(), "Deleting employee removes daily attendance");
        check(attendanceService.getAllRecords().isEmpty(), "Deleting employee removes monthly attendance");
    }

    private static void testPayrollAndAttendance() {
        FullTimeEmployee fullTime = new FullTimeEmployee("F1", "Full Time", "Engineering", "Developer",
                EmploymentStatus.ACTIVE, new BigDecimal("22000"));
        HourlyEmployee hourly = new HourlyEmployee("H1", "Hourly", "Operations", "Assistant",
                EmploymentStatus.ACTIVE, new BigDecimal("100"), new BigDecimal("8"));
        AttendanceRecord record = new AttendanceRecord("F1", YearMonth.of(2026, 10), 20, 2);
        PayrollService payroll = new PayrollService(new BigDecimal("0.10"), new BigDecimal("0.10"), 22);
        PayrollService.SalaryBreakdown fullTimePay = payroll.calculate(fullTime, record);
        equal("22000.00", fullTimePay.grossSalary().toPlainString(), "Full-time gross");
        equal("2200.00", fullTimePay.taxDeduction().toPlainString(), "Full-time tax");
        equal("200.00", fullTimePay.attendancePenalty().toPlainString(), "Full-time absence penalty");
        equal("19600.00", fullTimePay.netSalary().toPlainString(), "Full-time net");

        AttendanceRecord hourlyAttendance = new AttendanceRecord("H1", YearMonth.of(2026, 10), 18, 3);
        PayrollService.SalaryBreakdown hourlyPay = payroll.calculate(hourly, hourlyAttendance);
        equal("14400.00", hourlyPay.grossSalary().toPlainString(), "Hourly gross");
        equal("1440.00", hourlyPay.taxDeduction().toPlainString(), "Hourly tax");
        equal("240.00", hourlyPay.attendancePenalty().toPlainString(), "Hourly absence penalty");
        equal("12720.00", hourlyPay.netSalary().toPlainString(), "Hourly net");
        check(payroll.calculate(hourly, null).grossSalary().signum() == 0, "Missing hourly attendance yields zero gross");
    }

    private static void testSearchAndFilters() {
        Employee first = new FullTimeEmployee("A1", "A", "Engineering", "Developer",
                EmploymentStatus.ACTIVE, BigDecimal.TEN);
        Employee second = new HourlyEmployee("B1", "B", "Operations", "Developer",
                EmploymentStatus.INACTIVE, BigDecimal.ONE, BigDecimal.ONE);
        EmployeeService service = new EmployeeService(List.of(first, second));
        check(service.findById("a1").orElseThrow() == first, "Search is case-insensitive");
        check(service.filterByDepartment("engineering").size() == 1, "Department filter");
        check(service.filterByDesignation("Developer").size() == 2, "Designation filter");
        check(service.filterByStatus(EmploymentStatus.INACTIVE).size() == 1, "Status filter");
    }

    private static void testValidation() {
        expectInvalid(() -> new FullTimeEmployee("X", "Name", "Dept", "Role",
                EmploymentStatus.ACTIVE, new BigDecimal("-1")), "Negative monthly salary rejected");
        expectInvalid(() -> new HourlyEmployee("X", "Name", "Dept", "Role",
                EmploymentStatus.ACTIVE, BigDecimal.ONE, new BigDecimal("-1")), "Negative hours rejected");
        expectInvalid(() -> new AttendanceRecord("X", YearMonth.of(2026, 2), 20, 10),
                "Attendance exceeding days in month rejected");
        expectInvalid(() -> new AttendanceRecord(" ", YearMonth.of(2026, 2), 1, 0),
                "Missing employee ID rejected");
    }

    private static void testCsvPersistence() throws Exception {
        Path directory = Files.createTempDirectory("payroll-tests");
        Path employeeFile = directory.resolve("employees.csv");
        Path attendanceFile = directory.resolve("attendance.csv");
        Path dailyAttendanceFile = directory.resolve("attendance-days.csv");
        try {
            CsvEmployeeRepository employeeRepository = new CsvEmployeeRepository(employeeFile);
            CsvAttendanceRepository attendanceRepository = new CsvAttendanceRepository(attendanceFile);
            CsvDailyAttendanceRepository dailyAttendanceRepository =
                    new CsvDailyAttendanceRepository(dailyAttendanceFile);
            check(employeeRepository.load().isEmpty(), "Missing employee CSV loads safely");
            check(attendanceRepository.load().isEmpty(), "Missing attendance CSV loads safely");
            check(dailyAttendanceRepository.load().isEmpty(), "Missing daily attendance CSV loads safely");
            Files.createFile(employeeFile);
            Files.createFile(attendanceFile);
            Files.createFile(dailyAttendanceFile);
            check(employeeRepository.load().isEmpty(), "Empty employee CSV loads safely");
            check(attendanceRepository.load().isEmpty(), "Empty attendance CSV loads safely");
            check(dailyAttendanceRepository.load().isEmpty(), "Empty daily attendance CSV loads safely");

            Employee employee = new FullTimeEmployee("CSV1", "Name, With Comma", "Engineering",
                    "Developer", EmploymentStatus.ACTIVE, new BigDecimal("1234.56"));
            employeeRepository.save(List.of(employee));
            Employee loadedEmployee = employeeRepository.load().get(0);
            equal(employee.getName(), loadedEmployee.getName(), "Quoted CSV field round-trip");
            equal("1234.56", loadedEmployee.getMonthlySalary().toPlainString(), "Currency CSV round-trip");

            AttendanceRecord attendance = new AttendanceRecord("CSV1", YearMonth.of(2026, 10), 20, 2);
            attendanceRepository.save(List.of(attendance));
            AttendanceRecord loadedAttendance = attendanceRepository.load().get(0);
            equal(20, loadedAttendance.getPresentDays(), "Attendance CSV round-trip");
            equal(2, loadedAttendance.getAbsentDays(), "Absence CSV round-trip");
            DailyAttendanceRecord dailyRecord = new DailyAttendanceRecord(
                    "CSV1", LocalDate.of(2026, 10, 5), AttendanceStatus.PRESENT);
            dailyAttendanceRepository.save(List.of(dailyRecord));
            DailyAttendanceRecord loadedDailyRecord = dailyAttendanceRepository.load().get(0);
            equal(dailyRecord.getDate().toString(), loadedDailyRecord.getDate().toString(),
                    "Daily date CSV round-trip");
            equal(dailyRecord.getStatus().name(), loadedDailyRecord.getStatus().name(),
                    "Daily status CSV round-trip");

            EmployeeService employees = new EmployeeService(List.of(loadedEmployee));
            AttendanceService service = new AttendanceService(employees, List.of(loadedAttendance));
            service.loadDailyRecords(List.of(loadedDailyRecord));
            check(service.find("csv1", YearMonth.of(2026, 10)).isPresent(), "Attendance service lookup");
            check(service.getAllDailyRecords().size() == 1, "Loaded daily attendance available after restart");

            AttendanceService reconstructed = new AttendanceService(employees, List.of());
            reconstructed.loadDailyRecords(List.of(loadedDailyRecord));
            equal(1, reconstructed.find("CSV1", YearMonth.of(2026, 10)).orElseThrow().getPresentDays(),
                    "Daily records rebuild a missing monthly summary");
        } finally {
            Files.deleteIfExists(employeeFile);
            Files.deleteIfExists(attendanceFile);
            Files.deleteIfExists(dailyAttendanceFile);
            Files.deleteIfExists(directory);
        }
    }

    private static void expectInvalid(Runnable action, String label) {
        try {
            action.run();
            throw new AssertionError(label);
        } catch (IllegalArgumentException expected) {
            assertions++;
        }
    }

    private static void check(boolean condition, String label) {
        if (!condition) {
            throw new AssertionError(label);
        }
        assertions++;
    }

    private static void equal(String expected, String actual, String label) {
        if (!expected.equals(actual)) {
            throw new AssertionError(label + ": expected " + expected + ", got " + actual);
        }
        assertions++;
    }

    private static void equal(int expected, int actual, String label) {
        if (expected != actual) {
            throw new AssertionError(label + ": expected " + expected + ", got " + actual);
        }
        assertions++;
    }
}

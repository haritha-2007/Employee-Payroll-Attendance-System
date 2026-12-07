package ui;

import model.AttendanceRecord;
import model.Employee;
import model.EmploymentStatus;
import model.FullTimeEmployee;
import model.HourlyEmployee;
import repository.CsvAttendanceRepository;
import repository.CsvEmployeeRepository;
import service.AttendanceService;
import service.EmployeeService;
import service.PayrollService;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

public final class ConsoleApplication {
    private final EmployeeService employees;
    private final AttendanceService attendance;
    private final PayrollService payroll;
    private final CsvEmployeeRepository employeeRepository;
    private final CsvAttendanceRepository attendanceRepository;
    private final ConsoleInput input = new ConsoleInput(new Scanner(System.in));

    public ConsoleApplication(
            EmployeeService employees, AttendanceService attendance, PayrollService payroll,
            CsvEmployeeRepository employeeRepository, CsvAttendanceRepository attendanceRepository) {
        this.employees = employees;
        this.attendance = attendance;
        this.payroll = payroll;
        this.employeeRepository = employeeRepository;
        this.attendanceRepository = attendanceRepository;
    }

    public void run() {
        System.out.println("=== Employee Payroll & Attendance System ===");
        System.out.println("Loaded " + employees.size() + " employee record(s).");
        boolean running = true;
        while (running) {
            showMenu();
            Optional<String> choice = input.readLine("Select an option: ");
            if (choice.isEmpty()) {
                saveAndExit();
                return;
            }
            try {
                switch (choice.get().trim()) {
                    case "1" -> addEmployee();
                    case "2" -> showEmployees(employees.getAllEmployees());
                    case "3" -> searchEmployee();
                    case "4" -> filterEmployees();
                    case "5" -> recordAttendance();
                    case "6" -> showAttendance();
                    case "7" -> calculateSalary();
                    case "8" -> saveRecords();
                    case "9" -> {
                        saveAndExit();
                        running = false;
                    }
                    default -> System.out.println("Please enter a menu number from 1 to 9.");
                }
            } catch (IllegalArgumentException e) {
                System.out.println("Invalid input: " + e.getMessage());
            } catch (IOException e) {
                System.out.println("Could not save records: " + e.getMessage());
            }
            System.out.println();
        }
    }

    private void showMenu() {
        System.out.println("1. Add Employee");
        System.out.println("2. View All Employees");
        System.out.println("3. Search Employee");
        System.out.println("4. Filter Employees");
        System.out.println("5. Record Attendance");
        System.out.println("6. View Attendance");
        System.out.println("7. Calculate Salary");
        System.out.println("8. Save Records");
        System.out.println("9. Exit");
    }

    private void addEmployee() throws IOException {
        String id = input.readRequired("Employee ID: ");
        String name = input.readRequired("Name: ");
        String department = input.readRequired("Department: ");
        String designation = input.readRequired("Designation: ");
        EmploymentStatus status = readStatus();
        String type = input.readChoice("Employment type (1=Full-time, 2=Hourly): ", "1", "2");
        Employee employee;
        if (type.equals("1")) {
            employee = new FullTimeEmployee(id, name, department, designation, status,
                    input.readNonNegativeDecimal("Monthly salary: "));
        } else {
            employee = new HourlyEmployee(id, name, department, designation, status,
                    input.readNonNegativeDecimal("Hourly rate: "),
                    input.readNonNegativeDecimal("Scheduled hours per workday: "));
        }
        employees.addEmployee(employee);
        saveRecords();
        System.out.println("Employee added and saved.");
    }

    private EmploymentStatus readStatus() {
        String value = input.readChoice("Status (1=Active, 2=Inactive): ", "1", "2");
        return value.equals("1") ? EmploymentStatus.ACTIVE : EmploymentStatus.INACTIVE;
    }

    private void searchEmployee() {
        String id = input.readRequired("Employee ID to search: ");
        Optional<Employee> employee = employees.findById(id);
        if (employee.isPresent()) {
            showEmployees(List.of(employee.get()));
        } else {
            System.out.println("No employee found with ID " + id + ".");
        }
    }

    private void filterEmployees() {
        String choice = input.readChoice(
                "Filter by (1=Department, 2=Designation, 3=Employment status): ", "1", "2", "3");
        List<Employee> matches;
        if (choice.equals("1")) {
            matches = employees.filterByDepartment(input.readRequired("Department: "));
        } else if (choice.equals("2")) {
            matches = employees.filterByDesignation(input.readRequired("Designation: "));
        } else {
            String status = input.readChoice("Status (1=Active, 2=Inactive): ", "1", "2");
            matches = employees.filterByStatus(
                    status.equals("1") ? EmploymentStatus.ACTIVE : EmploymentStatus.INACTIVE);
        }
        showEmployees(matches);
    }

    private void recordAttendance() throws IOException {
        String id = input.readRequired("Employee ID: ");
        String monthText = input.readRequired("Month (YYYY-MM): ");
        YearMonth month;
        try {
            month = YearMonth.parse(monthText);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Month must use the YYYY-MM format.");
        }
        int present = input.readNonNegativeInteger("Present days: ");
        int absent = input.readNonNegativeInteger("Absent days: ");
        attendance.recordAttendance(new AttendanceRecord(id, month, present, absent));
        attendanceRepository.save(attendance.getAllRecords());
        System.out.println("Attendance recorded and saved.");
    }

    private void showAttendance() {
        List<AttendanceRecord> records = attendance.getAllRecords();
        if (records.isEmpty()) {
            System.out.println("No attendance records found.");
            return;
        }
        System.out.printf("%-14s %-10s %12s %12s%n", "Employee ID", "Month", "Present", "Absent");
        for (AttendanceRecord record : records) {
            System.out.printf("%-14s %-10s %12d %12d%n", record.getEmployeeId(), record.getMonth(),
                    record.getPresentDays(), record.getAbsentDays());
        }
    }

    private void calculateSalary() {
        String id = input.readRequired("Employee ID: ");
        Employee employee = employees.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Employee ID " + id + " was not found."));
        String monthText = input.readRequired("Payroll month (YYYY-MM): ");
        YearMonth month;
        try {
            month = YearMonth.parse(monthText);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Month must use the YYYY-MM format.");
        }
        AttendanceRecord record = attendance.find(employee.getId(), month).orElse(null);
        PayrollService.SalaryBreakdown result = payroll.calculate(employee, record);
        System.out.println("Salary for " + employee.getName() + " (" + employee.getEmploymentType()
                + ") - " + month);
        System.out.println("Gross salary:       " + currency(result.grossSalary()));
        System.out.println("Tax deduction:      " + currency(result.taxDeduction()));
        System.out.println("Attendance penalty: " + currency(result.attendancePenalty()));
        System.out.println("Net take-home:      " + currency(result.netSalary()));
        if (record == null && employee instanceof HourlyEmployee) {
            System.out.println("No attendance record exists for this month; hourly gross is currently zero.");
        }
    }

    private void showEmployees(List<Employee> list) {
        if (list.isEmpty()) {
            System.out.println("No matching employees found.");
            return;
        }
        System.out.printf("%-12s %-20s %-16s %-20s %-10s %-12s %s%n",
                "ID", "Name", "Department", "Designation", "Status", "Type", "Pay details");
        for (Employee employee : list) {
            String payDetails = employee.getMonthlySalary() != null
                    ? "Monthly " + currency(employee.getMonthlySalary())
                    : currency(employee.getHourlyRate()) + "/hr x "
                    + employee.getHoursPerDay().stripTrailingZeros().toPlainString() + " hrs/day";
            System.out.printf("%-12s %-20s %-16s %-20s %-10s %-12s %s%n",
                    employee.getId(), employee.getName(), employee.getDepartment(),
                    employee.getDesignation(), employee.getStatus(), employee.getEmploymentType(), payDetails);
        }
    }

    private void saveRecords() throws IOException {
        employeeRepository.save(employees.getAllEmployees());
        attendanceRepository.save(attendance.getAllRecords());
        System.out.println("Employee and attendance records saved.");
    }

    private void saveAndExit() {
        try {
            saveRecords();
            System.out.println("Goodbye.");
        } catch (IOException e) {
            System.out.println("Could not save records before exit: " + e.getMessage());
        }
    }

    private static String currency(BigDecimal amount) {
        return amount.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
    }
}

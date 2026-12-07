package repository;

import model.Employee;
import model.EmploymentStatus;
import model.FullTimeEmployee;
import model.HourlyEmployee;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CsvEmployeeRepository {
    private static final String HEADER =
            "employeeId,name,department,designation,status,employmentType,monthlySalary,hourlyRate,hoursPerDay";
    private final Path file;

    public CsvEmployeeRepository(Path file) {
        this.file = file;
    }

    public List<Employee> load() throws IOException {
        List<Employee> employees = new ArrayList<>();
        if (!Files.exists(file) || Files.size(file) == 0) {
            return employees;
        }
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        if (lines.isEmpty() || lines.stream().allMatch(String::isBlank)) {
            return employees;
        }
        if (!lines.get(0).trim().equals(HEADER)) {
            throw new IOException("Unexpected employee CSV header in " + file + ".");
        }
        for (int index = 1; index < lines.size(); index++) {
            if (lines.get(index).isBlank()) {
                continue;
            }
            try {
                List<String> fields = CsvSupport.parseLine(lines.get(index));
                if (fields.size() != 9) {
                    throw new IllegalArgumentException("Expected 9 CSV columns.");
                }
                String type = fields.get(5).trim().toUpperCase(Locale.ROOT);
                Employee employee;
                if (type.equals("FULL_TIME")) {
                    employee = new FullTimeEmployee(fields.get(0), fields.get(1), fields.get(2), fields.get(3),
                            EmploymentStatus.fromString(fields.get(4)), new BigDecimal(fields.get(6)));
                } else if (type.equals("HOURLY")) {
                    employee = new HourlyEmployee(fields.get(0), fields.get(1), fields.get(2), fields.get(3),
                            EmploymentStatus.fromString(fields.get(4)), new BigDecimal(fields.get(7)),
                            new BigDecimal(fields.get(8)));
                } else {
                    throw new IllegalArgumentException("Unknown employment type: " + fields.get(5));
                }
                employees.add(employee);
            } catch (RuntimeException e) {
                throw new IOException("Invalid employee CSV row " + (index + 1) + " in " + file
                        + ": " + e.getMessage(), e);
            }
        }
        return employees;
    }

    public void save(List<Employee> employees) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (Employee employee : employees) {
            List<String> fields = List.of(
                    employee.getId(), employee.getName(), employee.getDepartment(), employee.getDesignation(),
                    employee.getStatus().name(), employee.getEmploymentType(),
                    employee.getMonthlySalary() == null ? "" : employee.getMonthlySalary().toPlainString(),
                    employee.getHourlyRate() == null ? "" : employee.getHourlyRate().toPlainString(),
                    employee.getHoursPerDay() == null ? "" : employee.getHoursPerDay().toPlainString());
            lines.add(fields.stream().map(CsvSupport::encodeField)
                    .reduce((left, right) -> left + "," + right).orElse(""));
        }
        writeLines(lines);
    }

    private void writeLines(List<String> lines) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.write(file, lines, StandardCharsets.UTF_8);
    }
}

package service;

import model.Employee;
import model.EmploymentStatus;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class EmployeeService {
    private final Map<String, Employee> employees = new LinkedHashMap<>();

    public EmployeeService(Collection<Employee> initialEmployees) {
        for (Employee employee : initialEmployees) {
            addEmployee(employee);
        }
    }

    public void addEmployee(Employee employee) {
        String key = employee.getId().toLowerCase(Locale.ROOT);
        if (employees.containsKey(key)) {
            throw new IllegalArgumentException("An employee with ID " + employee.getId() + " already exists.");
        }
        employees.put(key, employee);
    }

    public void removeEmployee(String id) {
        Employee removed = employees.remove(id.trim().toLowerCase(Locale.ROOT));
        if (removed == null) {
            throw new IllegalArgumentException("Employee ID " + id + " was not found.");
        }
    }

    public Optional<Employee> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(employees.get(id.trim().toLowerCase(Locale.ROOT)));
    }

    public List<Employee> getAllEmployees() {
        List<Employee> result = new ArrayList<>(employees.values());
        result.sort(Comparator.comparing(Employee::getId, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    public List<Employee> filterByDepartment(String department) {
        return getAllEmployees().stream()
                .filter(employee -> employee.getDepartment().equalsIgnoreCase(department.trim()))
                .toList();
    }

    public List<Employee> filterByDesignation(String designation) {
        return getAllEmployees().stream()
                .filter(employee -> employee.getDesignation().equalsIgnoreCase(designation.trim()))
                .toList();
    }

    public List<Employee> filterByStatus(EmploymentStatus status) {
        return getAllEmployees().stream()
                .filter(employee -> employee.getStatus() == status)
                .toList();
    }

    public int size() {
        return employees.size();
    }
}

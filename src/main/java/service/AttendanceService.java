package service;

import model.AttendanceRecord;
import model.AttendanceStatus;
import model.DailyAttendanceRecord;
import model.Employee;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class AttendanceService {
    private final EmployeeService employeeService;
    private final Map<String, AttendanceRecord> records = new LinkedHashMap<>();
    private final Map<String, DailyAttendanceRecord> dailyRecords = new LinkedHashMap<>();

    public AttendanceService(EmployeeService employeeService, Collection<AttendanceRecord> initialRecords) {
        this.employeeService = employeeService;
        for (AttendanceRecord record : initialRecords) {
            recordAttendance(record);
        }
    }

    public void recordAttendance(AttendanceRecord record) {
        Employee employee = employeeService.findById(record.getEmployeeId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Employee ID " + record.getEmployeeId() + " was not found."));
        records.put(key(employee.getId(), record.getMonth()), record);
    }

    public void loadDailyRecords(Collection<DailyAttendanceRecord> initialRecords) {
        Set<String> existingMonthlyKeys = new HashSet<>(records.keySet());
        for (DailyAttendanceRecord record : initialRecords) {
            Employee employee = employeeService.findById(record.getEmployeeId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Employee ID " + record.getEmployeeId() + " was not found."));
            String recordKey = dailyKey(employee.getId(), record.getDate());
            if (dailyRecords.putIfAbsent(recordKey, record) != null) {
                throw new IllegalArgumentException("Duplicate attendance record for employee "
                        + employee.getId() + " on " + record.getDate() + ".");
            }
            YearMonth month = YearMonth.from(record.getDate());
            String monthlyRecordKey = key(employee.getId(), month);
            if (!existingMonthlyKeys.contains(monthlyRecordKey)) {
                AttendanceRecord current = records.get(monthlyRecordKey);
                int presentDays = current == null ? 0 : current.getPresentDays();
                int absentDays = current == null ? 0 : current.getAbsentDays();
                if (record.getStatus() == AttendanceStatus.PRESENT) {
                    presentDays++;
                } else {
                    absentDays++;
                }
                records.put(monthlyRecordKey,
                        new AttendanceRecord(employee.getId(), month, presentDays, absentDays));
            }
        }
    }

    public void recordDailyAttendance(DailyAttendanceRecord record) {
        Employee employee = employeeService.findById(record.getEmployeeId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Employee ID " + record.getEmployeeId() + " was not found."));
        String normalizedId = employee.getId();
        String dailyRecordKey = dailyKey(normalizedId, record.getDate());
        if (dailyRecords.containsKey(dailyRecordKey)) {
            throw new IllegalArgumentException("Attendance has already been recorded for "
                    + employee.getName() + " on " + record.getDate() + ".");
        }

        YearMonth month = YearMonth.from(record.getDate());
        AttendanceRecord current = records.get(key(normalizedId, month));
        int presentDays = current == null ? 0 : current.getPresentDays();
        int absentDays = current == null ? 0 : current.getAbsentDays();
        if (record.getStatus() == AttendanceStatus.PRESENT) {
            presentDays++;
        } else {
            absentDays++;
        }
        AttendanceRecord updatedMonthlyRecord =
                new AttendanceRecord(normalizedId, month, presentDays, absentDays);
        dailyRecords.put(dailyRecordKey, new DailyAttendanceRecord(
                normalizedId, record.getDate(), record.getStatus()));
        records.put(key(normalizedId, month), updatedMonthlyRecord);
    }

    public Optional<AttendanceRecord> find(String employeeId, YearMonth month) {
        return Optional.ofNullable(records.get(key(employeeId, month)));
    }

    public List<AttendanceRecord> getAllRecords() {
        List<AttendanceRecord> result = new ArrayList<>(records.values());
        result.sort(Comparator.comparing(AttendanceRecord::getMonth)
                .thenComparing(AttendanceRecord::getEmployeeId, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    public List<DailyAttendanceRecord> getAllDailyRecords() {
        List<DailyAttendanceRecord> result = new ArrayList<>(dailyRecords.values());
        result.sort(Comparator.comparing(DailyAttendanceRecord::getDate).reversed()
                .thenComparing(DailyAttendanceRecord::getEmployeeId, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    public void removeAttendanceForEmployee(String employeeId) {
        String normalizedId = employeeId.trim();
        records.entrySet().removeIf(entry ->
                entry.getValue().getEmployeeId().equalsIgnoreCase(normalizedId));
        dailyRecords.entrySet().removeIf(entry ->
                entry.getValue().getEmployeeId().equalsIgnoreCase(normalizedId));
    }

    private static String key(String employeeId, YearMonth month) {
        return employeeId.trim().toLowerCase(Locale.ROOT) + "|" + month;
    }

    private static String dailyKey(String employeeId, LocalDate date) {
        return employeeId.trim().toLowerCase(Locale.ROOT) + "|" + date;
    }
}

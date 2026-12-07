package repository;

import model.AttendanceStatus;
import model.DailyAttendanceRecord;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CsvDailyAttendanceRepository {
    private static final String HEADER = "employeeId,date,status";
    private final Path file;

    public CsvDailyAttendanceRepository(Path file) {
        this.file = file;
    }

    public List<DailyAttendanceRecord> load() throws IOException {
        List<DailyAttendanceRecord> records = new ArrayList<>();
        if (!Files.exists(file) || Files.size(file) == 0) {
            return records;
        }
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        if (lines.isEmpty() || lines.stream().allMatch(String::isBlank)) {
            return records;
        }
        if (!lines.get(0).trim().equals(HEADER)) {
            throw new IOException("Unexpected daily attendance CSV header in " + file + ".");
        }
        for (int index = 1; index < lines.size(); index++) {
            if (lines.get(index).isBlank()) {
                continue;
            }
            try {
                List<String> fields = CsvSupport.parseLine(lines.get(index));
                if (fields.size() != 3) {
                    throw new IllegalArgumentException("Expected 3 CSV columns.");
                }
                records.add(new DailyAttendanceRecord(
                        fields.get(0), LocalDate.parse(fields.get(1)),
                        AttendanceStatus.valueOf(fields.get(2).trim().toUpperCase(Locale.ROOT))));
            } catch (RuntimeException e) {
                throw new IOException("Invalid daily attendance CSV row " + (index + 1) + " in "
                        + file + ": " + e.getMessage(), e);
            }
        }
        return records;
    }

    public void save(List<DailyAttendanceRecord> records) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (DailyAttendanceRecord record : records) {
            lines.add(CsvSupport.encodeField(record.getEmployeeId()) + ","
                    + record.getDate() + "," + record.getStatus());
        }
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.write(file, lines, StandardCharsets.UTF_8);
    }
}

package repository;

import model.AttendanceRecord;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

public final class CsvAttendanceRepository {
    private static final String HEADER = "employeeId,month,presentDays,absentDays";
    private final Path file;

    public CsvAttendanceRepository(Path file) {
        this.file = file;
    }

    public List<AttendanceRecord> load() throws IOException {
        List<AttendanceRecord> records = new ArrayList<>();
        if (!Files.exists(file) || Files.size(file) == 0) {
            return records;
        }
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        if (lines.isEmpty() || lines.stream().allMatch(String::isBlank)) {
            return records;
        }
        if (!lines.get(0).trim().equals(HEADER)) {
            throw new IOException("Unexpected attendance CSV header in " + file + ".");
        }
        for (int index = 1; index < lines.size(); index++) {
            if (lines.get(index).isBlank()) {
                continue;
            }
            try {
                List<String> fields = CsvSupport.parseLine(lines.get(index));
                if (fields.size() != 4) {
                    throw new IllegalArgumentException("Expected 4 CSV columns.");
                }
                records.add(new AttendanceRecord(fields.get(0), YearMonth.parse(fields.get(1)),
                        Integer.parseInt(fields.get(2)), Integer.parseInt(fields.get(3))));
            } catch (RuntimeException e) {
                throw new IOException("Invalid attendance CSV row " + (index + 1) + " in " + file
                        + ": " + e.getMessage(), e);
            }
        }
        return records;
    }

    public void save(List<AttendanceRecord> records) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (AttendanceRecord record : records) {
            lines.add(CsvSupport.encodeField(record.getEmployeeId()) + ","
                    + record.getMonth() + "," + record.getPresentDays() + "," + record.getAbsentDays());
        }
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.write(file, lines, StandardCharsets.UTF_8);
    }
}

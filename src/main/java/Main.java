import repository.CsvAttendanceRepository;
import repository.CsvDailyAttendanceRepository;
import repository.CsvEmployeeRepository;
import service.AttendanceService;
import service.EmployeeService;
import service.PayrollService;
import ui.PayrollDashboard;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;

public class Main {
    public static void main(String[] args) {
        Path dataDirectory = Path.of("data");
        CsvEmployeeRepository employeeRepository =
                new CsvEmployeeRepository(dataDirectory.resolve("employees.csv"));
        CsvAttendanceRepository attendanceRepository =
                new CsvAttendanceRepository(dataDirectory.resolve("attendance.csv"));
        CsvDailyAttendanceRepository dailyAttendanceRepository =
                new CsvDailyAttendanceRepository(dataDirectory.resolve("attendance-days.csv"));

        try {
            EmployeeService employeeService = new EmployeeService(employeeRepository.load());
            AttendanceService attendanceService =
                    new AttendanceService(employeeService, attendanceRepository.load());
            attendanceService.loadDailyRecords(dailyAttendanceRepository.load());
            PayrollService payrollService = new PayrollService(
                    new BigDecimal("0.10"), new BigDecimal("0.10"), 22);

            SwingUtilities.invokeLater(() -> {
                PayrollDashboard dashboard = new PayrollDashboard(
                        employeeService, attendanceService, payrollService,
                        employeeRepository, attendanceRepository, dailyAttendanceRepository);
                dashboard.setVisible(true);
            });
        } catch (IOException | IllegalArgumentException e) {
            String message = "Unable to load application data:\n" + e.getMessage();
            System.err.println(message);
            JOptionPane.showMessageDialog(null, message, "Startup error", JOptionPane.ERROR_MESSAGE);
        }
    }
}

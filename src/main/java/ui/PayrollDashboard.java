package ui;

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

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Locale;

@SuppressWarnings("serial")
public final class PayrollDashboard extends JFrame {
    private static final long serialVersionUID = 1L;
    private static final Color NAVY = new Color(24, 35, 56);
    private static final Color BACKGROUND = new Color(245, 247, 251);
    private static final Color WHITE = Color.WHITE;
    private static final Color TEXT = new Color(36, 46, 63);
    private static final Color MUTED = new Color(119, 130, 148);
    private static final Color BLUE = new Color(63, 112, 231);
    private static final Color GREEN = new Color(39, 154, 111);
    private static final Color RED = new Color(215, 83, 91);
    private static final Color BORDER = new Color(228, 233, 241);

    private final EmployeeService employees;
    private final AttendanceService attendance;
    private final PayrollService payroll;
    private final CsvEmployeeRepository employeeRepository;
    private final CsvAttendanceRepository attendanceRepository;
    private final CsvDailyAttendanceRepository dailyAttendanceRepository;

    private final CardLayout pageLayout = new CardLayout();
    private final JPanel pageCards = new JPanel(pageLayout);
    private final JLabel pageTitle = new JLabel("Dashboard");

    private final DefaultTableModel employeeTableModel = tableModel(
            "Employee ID", "Name", "Department", "Designation", "Type", "Status", "Monthly / Hourly pay");
    private final JTable employeeTable = createTable(employeeTableModel);
    private final JTextField employeeSearch = new JTextField(22);
    private final JComboBox<String> employeeFilter = new JComboBox<>();

    private final DefaultTableModel attendanceTableModel = tableModel(
            "Date", "Employee ID", "Employee", "Status", "Monthly penalty");
    private final JTable attendanceTable = createTable(attendanceTableModel);
    private final JComboBox<EmployeeChoice> attendanceEmployee = new JComboBox<>();
    private final JSpinner attendanceDate = dateSpinner(new Date(), "yyyy-MM-dd");
    private final JComboBox<AttendanceStatus> attendanceStatus =
            new JComboBox<>(AttendanceStatus.values());

    private final JComboBox<EmployeeChoice> payrollEmployee = new JComboBox<>();
    private final JSpinner payrollMonth = monthSpinner(new Date());
    private final JLabel payrollGross = new JLabel("0.00");
    private final JLabel payrollTax = new JLabel("0.00");
    private final JLabel payrollPenalty = new JLabel("0.00");
    private final JLabel payrollNet = new JLabel("0.00");

    private final JLabel totalEmployeesValue = new JLabel("0");
    private final JLabel presentTodayValue = new JLabel("0");
    private final JLabel absentTodayValue = new JLabel("0");
    private final JLabel monthlyPayrollValue = new JLabel("0.00");
    private final DefaultTableModel recentTableModel = tableModel("Date", "Employee", "Status");

    public PayrollDashboard(
            EmployeeService employees,
            AttendanceService attendance,
            PayrollService payroll,
            CsvEmployeeRepository employeeRepository,
            CsvAttendanceRepository attendanceRepository,
            CsvDailyAttendanceRepository dailyAttendanceRepository) {
        super("Employee Payroll & Attendance System");
        this.employees = employees;
        this.attendance = attendance;
        this.payroll = payroll;
        this.employeeRepository = employeeRepository;
        this.attendanceRepository = attendanceRepository;
        this.dailyAttendanceRepository = dailyAttendanceRepository;
        configureLookAndFeel();
        buildWindow();
        refreshAll();
    }

    private static void configureLookAndFeel() {
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("OptionPane.background", WHITE);
        UIManager.put("OptionPane.messageFont", new Font("Segoe UI", Font.PLAIN, 13));
    }

    private void buildWindow() {
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(1080, 700));
        setSize(1280, 820);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BACKGROUND);
        root.add(buildSidebar(), BorderLayout.WEST);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(BACKGROUND);
        content.add(buildHeader(), BorderLayout.NORTH);
        buildPages();
        content.add(pageCards, BorderLayout.CENTER);
        root.add(content, BorderLayout.CENTER);
        setContentPane(root);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                if (JOptionPane.showConfirmDialog(PayrollDashboard.this,
                        "Save all records and close the application?",
                        "Exit application", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE)
                        == JOptionPane.YES_OPTION) {
                    try {
                        saveAll();
                        dispose();
                    } catch (Exception e) {
                        showError("Records could not be saved. The application remains open.", e);
                    }
                }
            }
        });
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setBackground(NAVY);
        sidebar.setPreferredSize(new Dimension(235, 0));
        sidebar.setLayout(new BorderLayout());
        sidebar.setBorder(new EmptyBorder(24, 16, 20, 16));

        JPanel brand = new JPanel(new BorderLayout(0, 5));
        brand.setOpaque(false);
        JLabel mark = new JLabel("CN", SwingConstants.CENTER);
        mark.setOpaque(true);
        mark.setBackground(BLUE);
        mark.setForeground(WHITE);
        mark.setFont(new Font("Segoe UI", Font.BOLD, 16));
        mark.setPreferredSize(new Dimension(42, 42));
        JLabel appName = new JLabel("<html><b>CodeNova</b><br><span style='color:#A8B4C7'>Payroll Suite</span></html>");
        appName.setForeground(WHITE);
        appName.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        JPanel brandRow = new JPanel(new BorderLayout(12, 0));
        brandRow.setOpaque(false);
        brandRow.add(mark, BorderLayout.WEST);
        brandRow.add(appName, BorderLayout.CENTER);
        brand.add(brandRow, BorderLayout.NORTH);
        JLabel sectionLabel = new JLabel("WORKSPACE");
        sectionLabel.setForeground(new Color(142, 156, 178));
        sectionLabel.setFont(new Font("Segoe UI", Font.BOLD, 10));
        sectionLabel.setBorder(new EmptyBorder(32, 8, 10, 0));
        brand.add(sectionLabel, BorderLayout.CENTER);
        sidebar.add(brand, BorderLayout.NORTH);

        JPanel navigation = new JPanel();
        navigation.setOpaque(false);
        navigation.setLayout(new javax.swing.BoxLayout(navigation, javax.swing.BoxLayout.Y_AXIS));
        addNavigationButton(navigation, "Dashboard", "Dashboard", "▦");
        addNavigationButton(navigation, "Employees", "Employees", "♙");
        addNavigationButton(navigation, "Attendance", "Attendance", "◷");
        addNavigationButton(navigation, "Payroll", "Payroll", "$");
        sidebar.add(navigation, BorderLayout.CENTER);

        JLabel footer = new JLabel("<html>Employee Payroll<br>&amp; Attendance System<br><br>Java 17 · Local CSV storage</html>");
        footer.setForeground(new Color(157, 170, 190));
        footer.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        footer.setBorder(new EmptyBorder(12, 8, 4, 0));
        sidebar.add(footer, BorderLayout.SOUTH);
        return sidebar;
    }

    private void addNavigationButton(JPanel navigation, String page, String card, String symbol) {
        JButton button = new JButton("  " + symbol + "     " + page);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setForeground(WHITE);
        button.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        button.setPreferredSize(new Dimension(202, 46));
        button.addActionListener(event -> showPage(card));
        navigation.add(button);
        navigation.add(javax.swing.Box.createVerticalStrut(5));
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                new EmptyBorder(18, 30, 18, 30)));
        pageTitle.setFont(new Font("Segoe UI", Font.BOLD, 21));
        pageTitle.setForeground(TEXT);
        JLabel subtitle = new JLabel("Manage your people, attendance, and payroll");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(MUTED);
        JPanel titles = new JPanel(new BorderLayout(0, 3));
        titles.setOpaque(false);
        titles.add(pageTitle, BorderLayout.NORTH);
        titles.add(subtitle, BorderLayout.CENTER);

        JButton saveButton = primaryButton("Save records");
        saveButton.addActionListener(event -> performSave());
        header.add(titles, BorderLayout.WEST);
        header.add(saveButton, BorderLayout.EAST);
        return header;
    }

    private void buildPages() {
        pageCards.setBackground(BACKGROUND);
        pageCards.add(buildDashboardPage(), "Dashboard");
        pageCards.add(buildEmployeesPage(), "Employees");
        pageCards.add(buildAttendancePage(), "Attendance");
        pageCards.add(buildPayrollPage(), "Payroll");
    }

    private JPanel buildDashboardPage() {
        JPanel page = pagePanel();
        page.add(sectionHeading("Overview", "A live snapshot of workforce and payroll activity"),
                BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 22));
        body.setOpaque(false);
        JPanel cards = new JPanel(new java.awt.GridLayout(1, 4, 15, 0));
        cards.setOpaque(false);
        cards.add(metricCard("TOTAL EMPLOYEES", totalEmployeesValue, BLUE, "Employee records"));
        cards.add(metricCard("PRESENT TODAY", presentTodayValue, GREEN, "Marked present"));
        cards.add(metricCard("ABSENT TODAY", absentTodayValue, RED, "Marked absent"));
        cards.add(metricCard("MONTHLY NET PAYROLL", monthlyPayrollValue, new Color(133, 87, 190),
                "Current month estimate"));
        body.add(cards, BorderLayout.NORTH);

        JPanel recent = sectionPanel("Recent attendance", "Latest daily attendance entries");
        JTable recentTable = createTable(recentTableModel);
        recent.add(tableScroll(recentTable), BorderLayout.CENTER);
        JPanel quickLinks = new JPanel(new BorderLayout());
        quickLinks.setOpaque(false);
        JLabel note = new JLabel("Payroll totals use the configured tax and attendance rules.");
        note.setForeground(MUTED);
        note.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        JButton payrollLink = secondaryButton("Open payroll");
        payrollLink.addActionListener(event -> showPage("Payroll"));
        quickLinks.add(note, BorderLayout.WEST);
        quickLinks.add(payrollLink, BorderLayout.EAST);
        recent.add(quickLinks, BorderLayout.SOUTH);
        body.add(recent, BorderLayout.CENTER);
        page.add(body, BorderLayout.CENTER);
        return page;
    }

    private JPanel buildEmployeesPage() {
        JPanel page = pagePanel();
        page.add(sectionHeading("Employees", "Add, update, search, and organize employee records"),
                BorderLayout.NORTH);
        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setOpaque(false);

        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);
        employeeSearch.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        employeeSearch.setToolTipText("Search by ID, name, department, or designation");
        employeeSearch.putClientProperty("JTextField.placeholderText", "Search employees...");
        employeeSearch.addActionListener(event -> refreshEmployeeTable());
        employeeSearch.getDocument().addDocumentListener((SimpleDocumentListener) event -> refreshEmployeeTable());
        employeeFilter.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        employeeFilter.addActionListener(event -> refreshEmployeeTable());

        JPanel searchArea = new JPanel(new BorderLayout(10, 0));
        searchArea.setOpaque(false);
        searchArea.add(employeeSearch, BorderLayout.CENTER);
        searchArea.add(employeeFilter, BorderLayout.EAST);
        JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton add = primaryButton("+ Add employee");
        JButton edit = secondaryButton("Edit");
        JButton delete = dangerButton("Delete");
        add.addActionListener(event -> showEmployeeDialog(null));
        edit.addActionListener(event -> editSelectedEmployee());
        delete.addActionListener(event -> deleteSelectedEmployee());
        actions.add(add);
        actions.add(edit);
        actions.add(delete);
        toolbar.add(searchArea, BorderLayout.CENTER);
        toolbar.add(actions, BorderLayout.EAST);
        content.add(toolbar, BorderLayout.NORTH);

        JPanel tablePanel = sectionPanel("Employee directory", "Employee details and pay basis");
        tablePanel.add(tableScroll(employeeTable), BorderLayout.CENTER);
        content.add(tablePanel, BorderLayout.CENTER);
        page.add(content, BorderLayout.CENTER);
        return page;
    }

    private JPanel buildAttendancePage() {
        JPanel page = pagePanel();
        page.add(sectionHeading("Attendance", "Mark daily attendance and review monthly penalty totals"),
                BorderLayout.NORTH);
        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setOpaque(false);
        JPanel form = sectionPanel("Record attendance", "One status per employee for each calendar date");
        JPanel formRow = new JPanel(new GridBagLayout());
        formRow.setOpaque(false);
        addField(formRow, 0, "Employee", attendanceEmployee);
        addField(formRow, 1, "Attendance date", attendanceDate);
        addField(formRow, 2, "Status", attendanceStatus);
        JButton mark = primaryButton("Mark attendance");
        mark.addActionListener(event -> recordDailyAttendance());
        GridBagConstraints action = new GridBagConstraints();
        action.gridx = 3;
        action.gridy = 1;
        action.insets = new Insets(5, 10, 5, 0);
        action.anchor = GridBagConstraints.SOUTH;
        formRow.add(mark, action);
        form.add(formRow, BorderLayout.CENTER);
        content.add(form, BorderLayout.NORTH);

        JPanel tablePanel = sectionPanel("Attendance records",
                "Monthly totals and dated attendance entries with the calculated penalty");
        tablePanel.add(tableScroll(attendanceTable), BorderLayout.CENTER);
        content.add(tablePanel, BorderLayout.CENTER);
        page.add(content, BorderLayout.CENTER);
        return page;
    }

    private JPanel buildPayrollPage() {
        JPanel page = pagePanel();
        page.add(sectionHeading("Payroll", "Calculate a transparent monthly salary breakdown"),
                BorderLayout.NORTH);
        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setOpaque(false);

        JPanel selector = sectionPanel("Payroll period", "Choose an employee and month to calculate take-home pay");
        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        addField(row, 0, "Employee", payrollEmployee);
        addField(row, 1, "Payroll month", payrollMonth);
        JButton calculate = primaryButton("Calculate salary");
        calculate.addActionListener(event -> calculatePayroll());
        GridBagConstraints calculateConstraints = new GridBagConstraints();
        calculateConstraints.gridx = 2;
        calculateConstraints.gridy = 1;
        calculateConstraints.insets = new Insets(5, 10, 5, 0);
        calculateConstraints.anchor = GridBagConstraints.SOUTH;
        row.add(calculate, calculateConstraints);
        selector.add(row, BorderLayout.CENTER);
        content.add(selector, BorderLayout.NORTH);

        JPanel breakdown = sectionPanel("Salary breakdown", "Amounts are calculated by PayrollService using BigDecimal");
        JPanel metrics = new JPanel(new java.awt.GridLayout(2, 2, 14, 14));
        metrics.setOpaque(false);
        metrics.add(breakdownMetric("Gross salary", payrollGross, BLUE));
        metrics.add(breakdownMetric("Tax deduction", payrollTax, RED));
        metrics.add(breakdownMetric("Attendance penalty", payrollPenalty, new Color(201, 133, 46)));
        metrics.add(breakdownMetric("Net take-home", payrollNet, GREEN));
        breakdown.add(metrics, BorderLayout.CENTER);
        content.add(breakdown, BorderLayout.CENTER);
        page.add(content, BorderLayout.CENTER);
        return page;
    }

    private void showPage(String page) {
        pageLayout.show(pageCards, page);
        pageTitle.setText(page);
        if (page.equals("Dashboard")) {
            refreshDashboard();
        } else if (page.equals("Employees")) {
            refreshEmployeeTable();
        } else if (page.equals("Attendance")) {
            refreshAttendanceTable();
        }
    }

    private void refreshAll() {
        refreshEmployeeChoices();
        refreshEmployeeFilters();
        refreshEmployeeTable();
        refreshAttendanceTable();
        refreshDashboard();
    }

    private void refreshDashboard() {
        List<Employee> allEmployees = employees.getAllEmployees();
        totalEmployeesValue.setText(Integer.toString(allEmployees.size()));
        LocalDate today = LocalDate.now();
        int present = 0;
        int absent = 0;
        for (DailyAttendanceRecord record : attendance.getAllDailyRecords()) {
            if (record.getDate().equals(today)) {
                if (record.getStatus() == AttendanceStatus.PRESENT) {
                    present++;
                } else {
                    absent++;
                }
            }
        }
        presentTodayValue.setText(Integer.toString(present));
        absentTodayValue.setText(Integer.toString(absent));

        YearMonth currentMonth = YearMonth.now();
        BigDecimal netTotal = BigDecimal.ZERO;
        for (Employee employee : allEmployees) {
            if (employee.getStatus() != EmploymentStatus.ACTIVE) {
                continue;
            }
            AttendanceRecord record = attendance.find(employee.getId(), currentMonth).orElse(null);
            netTotal = netTotal.add(payroll.calculate(employee, record).netSalary());
        }
        monthlyPayrollValue.setText(currency(netTotal));

        recentTableModel.setRowCount(0);
        List<DailyAttendanceRecord> records = attendance.getAllDailyRecords();
        for (int i = 0; i < Math.min(records.size(), 8); i++) {
            DailyAttendanceRecord record = records.get(i);
            Employee employee = employees.findById(record.getEmployeeId()).orElse(null);
            recentTableModel.addRow(new Object[]{
                    record.getDate(), employee == null ? record.getEmployeeId() : employee.getName(),
                    statusText(record.getStatus())
            });
        }
    }

    private void refreshEmployeeFilters() {
        String selection = (String) employeeFilter.getSelectedItem();
        employeeFilter.removeAllItems();
        employeeFilter.addItem("All employees");
        employeeFilter.addItem("Active");
        employeeFilter.addItem("Inactive");
        employees.getAllEmployees().stream().map(Employee::getDepartment).distinct().sorted()
                .forEach(department -> employeeFilter.addItem("Department: " + department));
        employees.getAllEmployees().stream().map(Employee::getDesignation).distinct().sorted()
                .forEach(designation -> employeeFilter.addItem("Designation: " + designation));
        if (selection != null) {
            employeeFilter.setSelectedItem(selection);
        }
    }

    private void refreshEmployeeTable() {
        employeeTableModel.setRowCount(0);
        String query = employeeSearch.getText().trim().toLowerCase(Locale.ROOT);
        String filter = (String) employeeFilter.getSelectedItem();
        for (Employee employee : employees.getAllEmployees()) {
            if (!matchesFilter(employee, filter)) {
                continue;
            }
            String searchable = (employee.getId() + " " + employee.getName() + " "
                    + employee.getDepartment() + " " + employee.getDesignation()).toLowerCase(Locale.ROOT);
            if (!searchable.contains(query)) {
                continue;
            }
            String pay = employee.getMonthlySalary() != null
                    ? "Monthly " + currency(employee.getMonthlySalary())
                    : currency(employee.getHourlyRate()) + " / hr · "
                    + employee.getHoursPerDay().stripTrailingZeros().toPlainString() + " hrs/day";
            employeeTableModel.addRow(new Object[]{
                    employee.getId(), employee.getName(), employee.getDepartment(),
                    employee.getDesignation(), employee.getEmploymentType(),
                    employee.getStatus(), pay
            });
        }
    }

    private boolean matchesFilter(Employee employee, String filter) {
        if (filter == null || filter.equals("All employees")) {
            return true;
        }
        if (filter.equals("Active")) {
            return employee.getStatus() == EmploymentStatus.ACTIVE;
        }
        if (filter.equals("Inactive")) {
            return employee.getStatus() == EmploymentStatus.INACTIVE;
        }
        if (filter.startsWith("Department: ")) {
            return employee.getDepartment().equalsIgnoreCase(filter.substring("Department: ".length()));
        }
        if (filter.startsWith("Designation: ")) {
            return employee.getDesignation().equalsIgnoreCase(filter.substring("Designation: ".length()));
        }
        return true;
    }

    private void refreshEmployeeChoices() {
        EmployeeChoice selectedAttendance = (EmployeeChoice) attendanceEmployee.getSelectedItem();
        EmployeeChoice selectedPayroll = (EmployeeChoice) payrollEmployee.getSelectedItem();
        attendanceEmployee.removeAllItems();
        payrollEmployee.removeAllItems();
        for (Employee employee : employees.getAllEmployees()) {
            EmployeeChoice choice = new EmployeeChoice(employee);
            attendanceEmployee.addItem(choice);
            payrollEmployee.addItem(choice);
        }
        selectEmployee(attendanceEmployee, selectedAttendance);
        selectEmployee(payrollEmployee, selectedPayroll);
    }

    private static void selectEmployee(JComboBox<EmployeeChoice> combo, EmployeeChoice previous) {
        if (previous != null) {
            for (int i = 0; i < combo.getItemCount(); i++) {
                if (combo.getItemAt(i).employee().getId().equalsIgnoreCase(previous.employee().getId())) {
                    combo.setSelectedIndex(i);
                    return;
                }
            }
        }
        if (combo.getItemCount() > 0) {
            combo.setSelectedIndex(0);
        }
    }

    private void refreshAttendanceTable() {
        attendanceTableModel.setRowCount(0);
        for (AttendanceRecord record : attendance.getAllRecords()) {
            Employee employee = employees.findById(record.getEmployeeId()).orElse(null);
            String penalty = employee == null
                    ? currency(BigDecimal.ZERO)
                    : currency(payroll.calculate(employee, record).attendancePenalty());
            attendanceTableModel.addRow(new Object[]{
                    record.getMonth() + " · summary", record.getEmployeeId(),
                    employee == null ? "Unknown employee" : employee.getName(),
                    "Present: " + record.getPresentDays() + " · Absent: " + record.getAbsentDays(),
                    penalty
            });
        }
        for (DailyAttendanceRecord record : attendance.getAllDailyRecords()) {
            Employee employee = employees.findById(record.getEmployeeId()).orElse(null);
            AttendanceRecord monthly = attendance.find(record.getEmployeeId(),
                    YearMonth.from(record.getDate())).orElse(null);
            String penalty = monthly == null || employee == null
                    ? currency(BigDecimal.ZERO)
                    : currency(payroll.calculate(employee, monthly).attendancePenalty());
            attendanceTableModel.addRow(new Object[]{
                    record.getDate(), record.getEmployeeId(),
                    employee == null ? "Unknown employee" : employee.getName(),
                    statusText(record.getStatus()), penalty
            });
        }
    }

    private void showEmployeeDialog(Employee employee) {
        boolean editing = employee != null;
        JDialog dialog = new JDialog(this, editing ? "Edit employee" : "Add employee", true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(WHITE);
        form.setBorder(new EmptyBorder(22, 24, 14, 24));

        JTextField id = new JTextField(editing ? employee.getId() : "", 20);
        JTextField name = new JTextField(editing ? employee.getName() : "", 20);
        JTextField department = new JTextField(editing ? employee.getDepartment() : "", 20);
        JTextField designation = new JTextField(editing ? employee.getDesignation() : "", 20);
        JComboBox<String> type = new JComboBox<>(new String[]{"Full-time", "Hourly"});
        if (editing) {
            type.setSelectedItem(employee instanceof FullTimeEmployee ? "Full-time" : "Hourly");
            type.setEnabled(false);
        }
        JComboBox<EmploymentStatus> status = new JComboBox<>(EmploymentStatus.values());
        if (editing) {
            status.setSelectedItem(employee.getStatus());
        }
        JTextField monthlySalary = new JTextField(
                editing && employee.getMonthlySalary() != null ? employee.getMonthlySalary().toPlainString() : "", 20);
        JTextField hourlyRate = new JTextField(
                editing && employee.getHourlyRate() != null ? employee.getHourlyRate().toPlainString() : "", 20);
        JTextField hoursPerDay = new JTextField(
                editing && employee.getHoursPerDay() != null ? employee.getHoursPerDay().toPlainString() : "", 20);
        id.setEnabled(!editing);

        int row = 0;
        addFormRow(form, row++, "Employee ID", id);
        addFormRow(form, row++, "Name", name);
        addFormRow(form, row++, "Department", department);
        addFormRow(form, row++, "Designation", designation);
        addFormRow(form, row++, "Employment type", type);
        addFormRow(form, row++, "Employment status", status);
        addFormRow(form, row++, "Monthly salary", monthlySalary);
        addFormRow(form, row++, "Hourly rate", hourlyRate);
        addFormRow(form, row, "Scheduled hours / day", hoursPerDay);

        Runnable updatePayFields = () -> {
            boolean fullTime = type.getSelectedItem().equals("Full-time");
            monthlySalary.setEnabled(fullTime);
            hourlyRate.setEnabled(!fullTime);
            hoursPerDay.setEnabled(!fullTime);
        };
        type.addActionListener(event -> updatePayFields.run());
        updatePayFields.run();

        JPanel buttons = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 10));
        buttons.setBackground(WHITE);
        JButton cancel = secondaryButton("Cancel");
        JButton save = primaryButton(editing ? "Save changes" : "Add employee");
        cancel.addActionListener(event -> dialog.dispose());
        save.addActionListener(event -> {
            try {
                if (editing) {
                    String updatedName = requireText(name.getText(), "Name");
                    String updatedDepartment = requireText(department.getText(), "Department");
                    String updatedDesignation = requireText(designation.getText(), "Designation");
                    BigDecimal updatedMonthlySalary = null;
                    BigDecimal updatedHourlyRate = null;
                    BigDecimal updatedHoursPerDay = null;
                    if (employee instanceof FullTimeEmployee fullTime) {
                        updatedMonthlySalary = parseNonNegative(monthlySalary.getText(), "Monthly salary");
                    } else if (employee instanceof HourlyEmployee hourly) {
                        updatedHourlyRate = parseNonNegative(hourlyRate.getText(), "Hourly rate");
                        updatedHoursPerDay =
                                parseNonNegative(hoursPerDay.getText(), "Scheduled hours per day");
                    }
                    employee.setName(updatedName);
                    employee.setDepartment(updatedDepartment);
                    employee.setDesignation(updatedDesignation);
                    employee.setStatus((EmploymentStatus) status.getSelectedItem());
                    if (employee instanceof FullTimeEmployee fullTime) {
                        fullTime.setMonthlySalary(updatedMonthlySalary);
                    } else if (employee instanceof HourlyEmployee hourly) {
                        hourly.setHourlyRate(updatedHourlyRate);
                        hourly.setHoursPerDay(updatedHoursPerDay);
                    }
                } else {
                    Employee newEmployee;
                    if (type.getSelectedItem().equals("Full-time")) {
                        newEmployee = new FullTimeEmployee(id.getText(), name.getText(), department.getText(),
                                designation.getText(), (EmploymentStatus) status.getSelectedItem(),
                                parseNonNegative(monthlySalary.getText(), "Monthly salary"));
                    } else {
                        newEmployee = new HourlyEmployee(id.getText(), name.getText(), department.getText(),
                                designation.getText(), (EmploymentStatus) status.getSelectedItem(),
                                parseNonNegative(hourlyRate.getText(), "Hourly rate"),
                                parseNonNegative(hoursPerDay.getText(), "Scheduled hours per day"));
                    }
                    employees.addEmployee(newEmployee);
                }
                saveAll();
                refreshAll();
                dialog.dispose();
                showInfo(editing ? "Employee changes saved." : "Employee added successfully.");
            } catch (IllegalArgumentException e) {
                showError(e.getMessage());
            } catch (IOException e) {
                showError("The employee could not be saved to CSV.", e);
            }
        });
        buttons.add(cancel);
        buttons.add(save);

        dialog.add(form, BorderLayout.CENTER);
        dialog.add(buttons, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void editSelectedEmployee() {
        Employee employee = selectedEmployee();
        if (employee != null) {
            showEmployeeDialog(employee);
        }
    }

    private void deleteSelectedEmployee() {
        Employee employee = selectedEmployee();
        if (employee == null) {
            showError("Select an employee to delete.");
            return;
        }
        int confirmation = JOptionPane.showConfirmDialog(this,
                "Delete " + employee.getName() + " (" + employee.getId()
                        + ")? Their attendance records will also be removed.",
                "Confirm deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            attendance.removeAttendanceForEmployee(employee.getId());
            employees.removeEmployee(employee.getId());
            saveAll();
            refreshAll();
            showInfo("Employee and associated attendance records deleted.");
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        } catch (IOException e) {
            showError("The employee deletion could not be saved to CSV.", e);
        }
    }

    private Employee selectedEmployee() {
        int selectedRow = employeeTable.getSelectedRow();
        if (selectedRow < 0) {
            showError("Select an employee in the table first.");
            return null;
        }
        String id = employeeTableModel.getValueAt(employeeTable.convertRowIndexToModel(selectedRow), 0).toString();
        return employees.findById(id).orElse(null);
    }

    private void recordDailyAttendance() {
        EmployeeChoice selected = (EmployeeChoice) attendanceEmployee.getSelectedItem();
        if (selected == null) {
            showError("Add an employee before recording attendance.");
            return;
        }
        try {
            attendanceDate.commitEdit();
        } catch (java.text.ParseException e) {
            showError("Enter a valid attendance date using YYYY-MM-DD.");
            return;
        }
        LocalDate date = ((Date) attendanceDate.getValue()).toInstant()
                .atZone(ZoneId.systemDefault()).toLocalDate();
        AttendanceStatus status = (AttendanceStatus) attendanceStatus.getSelectedItem();
        try {
            attendance.recordDailyAttendance(
                    new DailyAttendanceRecord(selected.employee().getId(), date, status));
            saveAll();
            refreshAttendanceTable();
            refreshDashboard();
            showInfo("Attendance marked " + statusText(status).toLowerCase(Locale.ROOT)
                    + " for " + selected.employee().getName() + " on " + date + ".");
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        } catch (IOException e) {
            showError("Attendance was recorded but could not be saved to CSV.", e);
        }
    }

    private void calculatePayroll() {
        EmployeeChoice selected = (EmployeeChoice) payrollEmployee.getSelectedItem();
        if (selected == null) {
            showError("Add an employee before calculating payroll.");
            return;
        }
        try {
            payrollMonth.commitEdit();
        } catch (java.text.ParseException e) {
            showError("Enter a valid payroll month using YYYY-MM.");
            return;
        }
        LocalDate selectedDate = ((Date) payrollMonth.getValue()).toInstant()
                .atZone(ZoneId.systemDefault()).toLocalDate();
        YearMonth month = YearMonth.from(selectedDate);
        Employee employee = selected.employee();
        AttendanceRecord monthlyRecord = attendance.find(employee.getId(), month).orElse(null);
        PayrollService.SalaryBreakdown result = payroll.calculate(employee, monthlyRecord);
        payrollGross.setText(currency(result.grossSalary()));
        payrollTax.setText(currency(result.taxDeduction()));
        payrollPenalty.setText(currency(result.attendancePenalty()));
        payrollNet.setText(currency(result.netSalary()));
    }

    private void performSave() {
        try {
            saveAll();
            showInfo("Employee and attendance records saved.");
        } catch (IOException e) {
            showError("Records could not be saved.", e);
        }
    }

    private void saveAll() throws IOException {
        employeeRepository.save(employees.getAllEmployees());
        attendanceRepository.save(attendance.getAllRecords());
        dailyAttendanceRepository.save(attendance.getAllDailyRecords());
    }

    private void addField(JPanel panel, int column, String label, Component field) {
        GridBagConstraints labelConstraints = new GridBagConstraints();
        labelConstraints.gridx = column;
        labelConstraints.gridy = 0;
        labelConstraints.anchor = GridBagConstraints.WEST;
        labelConstraints.insets = new Insets(4, 0, 5, 14);
        JLabel title = new JLabel(label);
        title.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        title.setForeground(MUTED);
        panel.add(title, labelConstraints);

        GridBagConstraints fieldConstraints = new GridBagConstraints();
        fieldConstraints.gridx = column;
        fieldConstraints.gridy = 1;
        fieldConstraints.weightx = 1;
        fieldConstraints.fill = GridBagConstraints.HORIZONTAL;
        fieldConstraints.insets = new Insets(0, 0, 4, 14);
        field.setPreferredSize(new Dimension(180, 34));
        panel.add(field, fieldConstraints);
    }

    private static void addFormRow(JPanel panel, int row, String label, Component field) {
        GridBagConstraints labelConstraints = new GridBagConstraints();
        labelConstraints.gridx = 0;
        labelConstraints.gridy = row;
        labelConstraints.anchor = GridBagConstraints.WEST;
        labelConstraints.insets = new Insets(6, 0, 6, 16);
        JLabel title = new JLabel(label);
        title.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        title.setForeground(TEXT);
        panel.add(title, labelConstraints);

        GridBagConstraints fieldConstraints = new GridBagConstraints();
        fieldConstraints.gridx = 1;
        fieldConstraints.gridy = row;
        fieldConstraints.weightx = 1;
        fieldConstraints.fill = GridBagConstraints.HORIZONTAL;
        fieldConstraints.insets = new Insets(6, 0, 6, 0);
        field.setPreferredSize(new Dimension(270, 32));
        panel.add(field, fieldConstraints);
    }

    private JPanel pagePanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 20));
        panel.setBackground(BACKGROUND);
        panel.setBorder(new EmptyBorder(25, 30, 28, 30));
        return panel;
    }

    private JPanel sectionHeading(String title, String subtitle) {
        JPanel heading = new JPanel(new BorderLayout(0, 5));
        heading.setOpaque(false);
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 19));
        titleLabel.setForeground(TEXT);
        JLabel subtitleLabel = new JLabel(subtitle);
        subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitleLabel.setForeground(MUTED);
        heading.add(titleLabel, BorderLayout.NORTH);
        heading.add(subtitleLabel, BorderLayout.CENTER);
        return heading;
    }

    private JPanel sectionPanel(String title, String subtitle) {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(17, 18, 17, 18)));
        JPanel heading = new JPanel(new BorderLayout(0, 4));
        heading.setOpaque(false);
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        titleLabel.setForeground(TEXT);
        JLabel subtitleLabel = new JLabel(subtitle);
        subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        subtitleLabel.setForeground(MUTED);
        heading.add(titleLabel, BorderLayout.NORTH);
        heading.add(subtitleLabel, BorderLayout.CENTER);
        panel.add(heading, BorderLayout.NORTH);
        return panel;
    }

    private JPanel metricCard(String title, JLabel value, Color accent, String footnote) {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(16, 16, 15, 16)));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 10));
        titleLabel.setForeground(MUTED);
        value.setFont(new Font("Segoe UI", Font.BOLD, 25));
        value.setForeground(accent);
        JLabel footnoteLabel = new JLabel(footnote);
        footnoteLabel.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        footnoteLabel.setForeground(MUTED);
        card.add(titleLabel, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        card.add(footnoteLabel, BorderLayout.SOUTH);
        return card;
    }

    private JPanel breakdownMetric(String title, JLabel value, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(new Color(249, 250, 253));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(20, 20, 20, 20)));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        titleLabel.setForeground(MUTED);
        value.setFont(new Font("Segoe UI", Font.BOLD, 24));
        value.setForeground(accent);
        card.add(titleLabel, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private static JScrollPane tableScroll(JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));
        scroll.getViewport().setBackground(WHITE);
        return scroll;
    }

    private static JTable createTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.setForeground(TEXT);
        table.setRowHeight(34);
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(237, 240, 245));
        table.setSelectionBackground(new Color(231, 238, 253));
        table.setSelectionForeground(TEXT);
        table.setFillsViewportHeight(true);
        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 11));
        header.setForeground(MUTED);
        header.setBackground(new Color(249, 250, 252));
        header.setPreferredSize(new Dimension(0, 36));
        return table;
    }

    private static DefaultTableModel tableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private static JButton primaryButton(String text) {
        JButton button = new JButton(text);
        button.setBackground(BLUE);
        button.setForeground(WHITE);
        styleButton(button);
        return button;
    }

    private static JButton secondaryButton(String text) {
        JButton button = new JButton(text);
        button.setBackground(WHITE);
        button.setForeground(TEXT);
        button.setBorder(BorderFactory.createLineBorder(BORDER));
        styleButton(button);
        return button;
    }

    private static JButton dangerButton(String text) {
        JButton button = new JButton(text);
        button.setBackground(new Color(255, 246, 246));
        button.setForeground(RED);
        button.setBorder(BorderFactory.createLineBorder(new Color(245, 216, 218)));
        styleButton(button);
        return button;
    }

    private static void styleButton(JButton button) {
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setFocusPainted(false);
        button.setBorder(button.getBorder() == null
                ? BorderFactory.createEmptyBorder(9, 14, 9, 14)
                : BorderFactory.createCompoundBorder(button.getBorder(),
                new EmptyBorder(7, 12, 7, 12)));
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
    }

    private static JSpinner dateSpinner(Date date, String pattern) {
        JSpinner spinner = new JSpinner(new SpinnerDateModel(date, null, null, java.util.Calendar.DAY_OF_MONTH));
        spinner.setEditor(new JSpinner.DateEditor(spinner, pattern));
        return spinner;
    }

    private static JSpinner monthSpinner(Date date) {
        JSpinner spinner = new JSpinner(new SpinnerDateModel(date, null, null, java.util.Calendar.MONTH));
        spinner.setEditor(new JSpinner.DateEditor(spinner, "yyyy-MM"));
        return spinner;
    }

    private static BigDecimal parseNonNegative(String value, String label) {
        try {
            BigDecimal number = new BigDecimal(value.trim());
            if (number.signum() < 0) {
                throw new IllegalArgumentException(label + " cannot be negative.");
            }
            return number;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label + " must be a valid number.");
        }
    }

    private static String requireText(String value, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return value.trim();
    }

    private static String currency(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String statusText(AttendanceStatus status) {
        String value = status.name().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private void showInfo(String message) {
        JOptionPane.showMessageDialog(this, message, "Payroll system", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Please check your input", JOptionPane.ERROR_MESSAGE);
    }

    private void showError(String message, Exception exception) {
        JOptionPane.showMessageDialog(this, message + "\n" + exception.getMessage(),
                "Application error", JOptionPane.ERROR_MESSAGE);
    }

    private record EmployeeChoice(Employee employee) {
        @Override
        public String toString() {
            return employee.getId() + " · " + employee.getName();
        }
    }

    @FunctionalInterface
    private interface SimpleDocumentListener extends javax.swing.event.DocumentListener {
        void update(javax.swing.event.DocumentEvent event);

        @Override
        default void insertUpdate(javax.swing.event.DocumentEvent event) {
            update(event);
        }

        @Override
        default void removeUpdate(javax.swing.event.DocumentEvent event) {
            update(event);
        }

        @Override
        default void changedUpdate(javax.swing.event.DocumentEvent event) {
            update(event);
        }
    }
}

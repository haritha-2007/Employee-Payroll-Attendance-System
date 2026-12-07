# Employee Payroll & Attendance System

A Java 17 Swing desktop application for managing employees, daily attendance, and payroll. It uses the existing Java model, service, and repository layers, with local CSV files for persistent employee and attendance data.

## Project objectives

- Demonstrate Java object-oriented programming and the Collections Framework.
- Manage full-time and hourly employees through a common employee model.
- Record daily attendance and calculate transparent payroll deductions.
- Preserve records locally with Java File I/O and CSV.
- Practice input validation, exception handling, and small, maintainable packages.

## Features

- Dashboard with employee totals, present/absent counts for today, and current-month net payroll estimate.
- Add, list, search, edit, and delete employees.
- Filter employees by department, designation, or active/inactive status.
- Support full-time monthly salaries and hourly rates with scheduled daily hours.
- Record daily present/absent statuses and view dated attendance records.
- Calculate gross pay, tax, attendance penalty, and take-home pay.
- Automatically save employee and attendance records to `data/employees.csv`, `data/attendance.csv`, and `data/attendance-days.csv`.
- Handle missing or empty data files as empty datasets; report malformed CSV records clearly.
- Validate required fields, non-negative amounts and hours, month values, duplicate IDs, and attendance totals.

## Technologies

- Java 17
- Java Swing and AWT
- Java OOP and Java Collections Framework
- `BigDecimal` for currency calculations
- Java NIO File I/O and UTF-8 CSV files
- No third-party dependencies

## Folder structure

```text
task1/
├── data/
│   ├── attendance.csv
│   ├── attendance-days.csv   (created when daily attendance is first saved)
│   └── employees.csv
├── src/main/java/
│   ├── Main.java
│   ├── model/
│   ├── repository/
│   ├── service/
│   └── ui/
│       ├── ConsoleApplication.java   (retained legacy UI)
│       └── PayrollDashboard.java
├── tests/
│   └── PayrollSystemTests.java
└── README.md
```

## OOP concepts

- **Inheritance:** `FullTimeEmployee` and `HourlyEmployee` extend the abstract `Employee` base class.
- **Encapsulation:** employee data is private and is accessed or changed through validated getters and setters.
- **Polymorphism:** payroll requests gross pay and daily base pay from an `Employee`; each concrete employee type applies its own pay rule.
- **Abstraction:** services contain employee, attendance, and payroll operations; CSV repositories own persistence; the UI handles console interaction.
- **Collections:** `EmployeeService` maintains unique employees in a `LinkedHashMap`; attendance records use a keyed map, with sorted lists for display.

## Salary formulas and assumptions

All currency results are rounded to two decimal places using `RoundingMode.HALF_UP`.

Default payroll settings are a **10% tax rate**, a **10% attendance penalty rate**, and **22 standard working days per month**. These values are passed to `PayrollService` at startup and can be changed there.

- **Full-time gross:** the employee's configured monthly salary.
- **Hourly gross:** hourly rate × scheduled hours per workday × recorded present days. If no attendance exists for the selected month, hourly gross is zero.
- **Tax deduction:** gross salary × tax rate.
- **Daily base pay (full-time):** monthly salary ÷ 22 standard working days.
- **Daily base pay (hourly):** hourly rate × scheduled hours per workday.
- **Attendance penalty:** daily base pay × recorded absent days × penalty rate. The penalty is capped at gross salary remaining after tax, preventing negative take-home pay.
- **Net take-home:** gross salary − tax deduction − attendance penalty.

Attendance is recorded by employee and calendar month. Present plus absent days cannot exceed the number of calendar days in that month. Full-time monthly gross pay is not reduced for absences directly; the configured penalty is deducted separately. Hourly gross pay includes only present days.

The dashboard's monthly payroll card sums net pay for active employees in the current month. Dashboard present/absent counts are for records explicitly marked for the current date. Amounts are displayed without a currency symbol because no currency was specified by the project.

## CSV storage

The application loads CSV files from the `data` directory relative to the current working directory. Employee CSV rows contain identity, department, designation, status, employment type, and the relevant pay fields. `attendance.csv` retains the existing monthly summary format: employee ID, `YYYY-MM` month, present days, and absent days. Daily dated statuses are stored separately in `attendance-days.csv` with employee ID, date (`YYYY-MM-DD`), and status. This keeps the original monthly CSV and payroll backend compatible while adding date-level attendance.

CSV text fields are quoted and escaped when necessary (for example, a name containing a comma). Missing and zero-byte files safely load as empty data. The GUI saves changes after employee or attendance operations, through the **Save records** action, and when exiting. Keep the header rows intact; malformed headers or rows are reported rather than silently discarded. Removing an employee also removes their monthly and daily attendance records.

The included sample data has one employee of each type and October 2026 monthly attendance records. Daily attendance starts empty; dated records are added as the application is used.

## Installation and execution (VS Code terminal)

1. Install a JDK 17 distribution and verify it is available in the VS Code terminal:

   ```powershell
   java -version
   javac -version
   ```

2. Open the project folder in VS Code and open **Terminal → New Terminal**. From the project root, compile:

   ```powershell
   New-Item -ItemType Directory -Force out | Out-Null
   javac -d out (Get-ChildItem -Path src\main\java -Recurse -Filter *.java | ForEach-Object FullName)
   ```

3. Launch the desktop dashboard:

   ```powershell
   java -cp out Main
   ```

4. Use the sidebar to navigate between dashboard, employees, attendance, and payroll. Saving is automatic for employee and attendance changes; the **Save records** button saves all CSV files. Confirm the exit dialog to save and close. Existing console UI source remains in `ui/ConsoleApplication.java`, while `Main.java` starts the Swing dashboard.

To compile and run the included checks:

```powershell
New-Item -ItemType Directory -Force out | Out-Null
javac -d out (Get-ChildItem -Path src\main\java,tests -Recurse -Filter *.java | ForEach-Object FullName)
java -cp out PayrollSystemTests
```

## Sample dashboard

The application opens on the dashboard with summary cards and recent attendance. Employee, attendance, and payroll pages provide forms, tables, filtering, confirmation prompts, and salary breakdowns.

## Screenshots

## Screenshots

### 1. Dashboard
Displays employee statistics, attendance summary, and monthly payroll information.

![Dashboard](screenshots/dashboard.png)

### 2. Employee Management
Displays employee records and management options.

![Employee Management](screenshots/employees.png)

### 3. Attendance Management
Displays employee attendance records.

![Attendance Management](screenshots/attendance.png)

### 4. Payroll Management
Displays salary details, tax deductions, attendance penalties, and net pay.

![Payroll Management](screenshots/payroll.png)
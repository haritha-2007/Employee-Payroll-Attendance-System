package ui;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Optional;
import java.util.Scanner;
import java.util.Set;

final class ConsoleInput {
    private final Scanner scanner;

    ConsoleInput(Scanner scanner) {
        this.scanner = scanner;
    }

    Optional<String> readLine(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            return Optional.empty();
        }
        return Optional.of(scanner.nextLine().trim());
    }

    String readRequired(String prompt) {
        while (true) {
            Optional<String> value = readLine(prompt);
            if (value.isEmpty()) {
                throw new IllegalArgumentException("Input ended unexpectedly.");
            }
            if (!value.get().isEmpty()) {
                return value.get();
            }
            System.out.println("This field is required.");
        }
    }

    String readChoice(String prompt, String... allowedValues) {
        Set<String> allowed = Set.copyOf(Arrays.asList(allowedValues));
        while (true) {
            String value = readRequired(prompt);
            if (allowed.contains(value)) {
                return value;
            }
            System.out.println("Please enter one of: " + String.join(", ", allowedValues) + ".");
        }
    }

    BigDecimal readNonNegativeDecimal(String prompt) {
        while (true) {
            String value = readRequired(prompt);
            try {
                BigDecimal number = new BigDecimal(value);
                if (number.signum() >= 0) {
                    return number;
                }
                System.out.println("Value cannot be negative.");
            } catch (NumberFormatException e) {
                System.out.println("Enter a valid number (for example, 25.50).");
            }
        }
    }

    int readNonNegativeInteger(String prompt) {
        while (true) {
            String value = readRequired(prompt);
            try {
                int number = Integer.parseInt(value);
                if (number >= 0) {
                    return number;
                }
                System.out.println("Value cannot be negative.");
            } catch (NumberFormatException e) {
                System.out.println("Enter a whole number greater than or equal to zero.");
            }
        }
    }
}

package com.example.domoupravitel.service;

import com.example.domoupravitel.model.Apartment;
import com.example.domoupravitel.model.Building;
import com.example.domoupravitel.model.Company;
import com.example.domoupravitel.model.Employee;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;

@Service
public class FileService {
    private final Path paymentLogPath = Path.of("logs", "payments_registry.txt");

    public void appendPaymentLog(Company company,
                                 Employee employee,
                                 Building building,
                                 Apartment apartment,
                                 BigDecimal amount,
                                 LocalDateTime paymentDate) {
        try {
            Files.createDirectories(paymentLogPath.getParent());
        } catch (IOException ex) {
            System.err.println("Failed to create log directory: " + ex.getMessage());
            return;
        }

        String line = String.format("%s, %s, %s, %s, %s, %s%n",
                safe(company == null ? null : company.getName()),
                safe(employee == null ? null : employee.getName()),
                safe(building == null ? null : building.getAddress()),
                apartment == null ? "" : apartment.getApartmentNumber(),
                amount,
                paymentDate);

        try {
            Files.writeString(paymentLogPath, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ex) {
            System.err.println("Failed to write payment log: " + ex.getMessage());
        }
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}

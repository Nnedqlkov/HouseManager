package com.example.domoupravitel.service;

import com.example.domoupravitel.model.Building;
import com.example.domoupravitel.model.Employee;
import com.example.domoupravitel.repository.BuildingRepository;
import com.example.domoupravitel.repository.EmployeeRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class EmployeeService {
    private final EmployeeRepository employeeRepository;
    private final BuildingRepository buildingRepository;
    private final BuildingService buildingService;

    public EmployeeService(EmployeeRepository employeeRepository,
                           BuildingRepository buildingRepository,
                           BuildingService buildingService) {
        this.employeeRepository = employeeRepository;
        this.buildingRepository = buildingRepository;
        this.buildingService = buildingService;
    }

    public void releaseEmployee(Long employeeId) {
        if (employeeId == null) {
            throw new IllegalArgumentException("Employee id is required.");
        }

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found."));

        Long companyId = employee.getCompany() == null ? null : employee.getCompany().getId();
        if (companyId == null) {
            throw new IllegalStateException("Employee is missing a company.");
        }

        boolean hasRemainingEmployee = employeeRepository.findByCompanyId(companyId).stream()
                .anyMatch(e -> !e.getId().equals(employeeId));
        if (!hasRemainingEmployee) {
            throw new IllegalStateException("Cannot remove the last employee for company " + companyId + ".");
        }

        List<Building> buildingsToReassign = buildingRepository.findByEmployeeId(employeeId);
        if (!buildingsToReassign.isEmpty()) {
            buildingService.redistributeBuildings(buildingsToReassign, companyId, employeeId);
        }

        employeeRepository.delete(employee);
    }

    public void removeEmployee(Long employeeId) {
        releaseEmployee(employeeId);
    }
}

package com.example.domoupravitel.service;

import com.example.domoupravitel.model.Building;
import com.example.domoupravitel.model.Company;
import com.example.domoupravitel.model.Employee;
import com.example.domoupravitel.repository.BuildingRepository;
import com.example.domoupravitel.repository.CompanyRepository;
import com.example.domoupravitel.repository.EmployeeRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional
public class BuildingService {
    private final BuildingRepository buildingRepository;
    private final CompanyRepository companyRepository;
    private final EmployeeRepository employeeRepository;

    public BuildingService(BuildingRepository buildingRepository,
                           CompanyRepository companyRepository,
                           EmployeeRepository employeeRepository) {
        this.buildingRepository = buildingRepository;
        this.companyRepository = companyRepository;
        this.employeeRepository = employeeRepository;
    }

    public Building addBuilding(Building building) {
        return assignBuildingToEmployee(building, null, null);
    }

    public Building addBuilding(Building building, Long preferredEmployeeId) {
        return assignBuildingToEmployee(building, null, preferredEmployeeId);
    }

    public Employee findLeastLoadedEmployee(Long companyId) {
        return selectLeastLoadedEmployee(companyId, null);
    }

    public Building assignBuildingToEmployee(Building building) {
        return assignBuildingToEmployee(building, null, null);
    }

    public Building assignBuildingToEmployee(Building building, Long excludedEmployeeId) {
        return assignBuildingToEmployee(building, excludedEmployeeId, null);
    }

    private Building assignBuildingToEmployee(Building building,
                                              Long excludedEmployeeId,
                                              Long preferredEmployeeId) {
        if (building == null) {
            throw new IllegalArgumentException("Building is required.");
        }
        if (building.getCompany() == null || building.getCompany().getId() == null) {
            throw new IllegalArgumentException("Building company is required.");
        }

        Company company = companyRepository.findById(building.getCompany().getId())
                .orElseThrow(() -> new EntityNotFoundException("Company not found."));
        Employee assignedEmployee = selectLeastLoadedEmployee(company.getId(), excludedEmployeeId, preferredEmployeeId);

        building.setCompany(company);
        building.setEmployee(assignedEmployee);

        return buildingRepository.save(building);
    }

    private Employee selectLeastLoadedEmployee(Long companyId, Long excludedEmployeeId) {
        return selectLeastLoadedEmployee(companyId, excludedEmployeeId, null);
    }

    private Employee selectLeastLoadedEmployee(Long companyId,
                                               Long excludedEmployeeId,
                                               Long preferredEmployeeId) {
        List<Employee> employees = getAssignableEmployees(companyId, excludedEmployeeId);

        Optional<Employee> preferredEmployee = Optional.empty();
        if (preferredEmployeeId != null) {
            preferredEmployee = employees.stream()
                    .filter(employee -> preferredEmployeeId.equals(employee.getId()))
                    .findFirst();
            if (preferredEmployee.isEmpty()) {
                throw new IllegalArgumentException("Selected employee does not belong to the chosen company.");
            }
        }

        Map<Long, Long> loads = new HashMap<>();
        long minBuildings = Long.MAX_VALUE;
        for (Employee employee : employees) {
            long buildingCount = buildingRepository.countByEmployeeId(employee.getId());
            loads.put(employee.getId(), buildingCount);
            if (buildingCount < minBuildings) {
                minBuildings = buildingCount;
            }
        }

        if (preferredEmployee.isPresent()
                && loads.getOrDefault(preferredEmployee.get().getId(), Long.MAX_VALUE) == minBuildings) {
            return preferredEmployee.get();
        }

        Employee selected = null;
        for (Employee employee : employees) {
            if (loads.getOrDefault(employee.getId(), Long.MAX_VALUE) == minBuildings) {
                selected = employee;
                break;
            }
        }
        return selected;
    }

    public void redistributeBuildings(List<Building> buildings, Long companyId, Long excludedEmployeeId) {
        if (buildings == null || buildings.isEmpty()) {
            return;
        }
        List<Employee> employees = getAssignableEmployees(companyId, excludedEmployeeId);
        Map<Long, Long> loads = new HashMap<>();
        for (Employee employee : employees) {
            loads.put(employee.getId(), buildingRepository.countByEmployeeId(employee.getId()));
        }

        for (Building building : buildings) {
            Employee next = selectLeastLoadedEmployee(employees, loads);
            building.setEmployee(next);
            loads.put(next.getId(), loads.get(next.getId()) + 1);
        }
        buildingRepository.saveAll(buildings);
    }

    @Transactional(readOnly = true)
    public double calculateCompanyMonthlyRevenue(Long companyId) {
        if (companyId == null) {
            throw new IllegalArgumentException("Company id is required.");
        }
        return buildingRepository.findByCompanyId(companyId).stream()
                .mapToDouble(Building::getTotalMonthlyFee)
                .sum();
    }

    @Transactional(readOnly = true)
    public double calculateEmployeeMonthlyRevenue(Long employeeId) {
        if (employeeId == null) {
            throw new IllegalArgumentException("Employee id is required.");
        }
        return buildingRepository.findByEmployeeId(employeeId).stream()
                .mapToDouble(Building::getTotalMonthlyFee)
                .sum();
    }

    private List<Employee> getAssignableEmployees(Long companyId, Long excludedEmployeeId) {
        List<Employee> employees = employeeRepository.findByCompanyId(companyId);
        if (excludedEmployeeId != null) {
            employees = employees.stream()
                    .filter(employee -> !excludedEmployeeId.equals(employee.getId()))
                    .toList();
        }
        if (employees.isEmpty()) {
            throw new IllegalStateException("Cannot assign building: No employees found for this company.");
        }
        return employees;
    }

    private Employee selectLeastLoadedEmployee(List<Employee> employees, Map<Long, Long> loads) {
        Employee selected = null;
        long min = Long.MAX_VALUE;
        for (Employee employee : employees) {
            long current = loads.getOrDefault(employee.getId(), 0L);
            if (current < min) {
                min = current;
                selected = employee;
            }
        }
        if (selected == null) {
            throw new IllegalStateException("Cannot assign building: No employees found for this company.");
        }
        return selected;
    }
}

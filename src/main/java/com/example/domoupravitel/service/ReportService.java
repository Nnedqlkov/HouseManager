package com.example.domoupravitel.service;

import com.example.domoupravitel.model.Apartment;
import com.example.domoupravitel.repository.ApartmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional
public class ReportService {
    private final ApartmentRepository apartmentRepository;
    private final FeeService feeService;

    public ReportService(ApartmentRepository apartmentRepository, FeeService feeService) {
        this.apartmentRepository = apartmentRepository;
        this.feeService = feeService;
    }

    @Transactional(readOnly = true)
    public BigDecimal getTotalDueForCompany(Long companyId) {
        if (companyId == null) {
            throw new IllegalArgumentException("Company id is required.");
        }
        List<Apartment> apartments = apartmentRepository.findByBuildingCompanyIdAndPaidFalse(companyId);
        return sumTotalDue(apartments);
    }

    @Transactional(readOnly = true)
    public BigDecimal getTotalDueForBuilding(Long buildingId) {
        if (buildingId == null) {
            throw new IllegalArgumentException("Building id is required.");
        }
        List<Apartment> apartments = apartmentRepository.findByBuildingIdAndPaidFalse(buildingId);
        return sumTotalDue(apartments);
    }

    @Transactional(readOnly = true)
    public BigDecimal getTotalDueForEmployee(Long employeeId) {
        if (employeeId == null) {
            throw new IllegalArgumentException("Employee id is required.");
        }
        List<Apartment> apartments = apartmentRepository.findByBuildingEmployeeIdAndPaidFalse(employeeId);
        return sumTotalDue(apartments);
    }

    private BigDecimal sumTotalDue(List<Apartment> apartments) {
        BigDecimal total = BigDecimal.ZERO;
        for (Apartment apartment : apartments) {
            if (apartment.getId() == null) {
                continue;
            }
            total = total.add(feeService.calculateMonthlyFee(apartment.getId()));
        }
        return total;
    }
}

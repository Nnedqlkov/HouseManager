package com.example.domoupravitel.service;

import com.example.domoupravitel.model.Company;
import com.example.domoupravitel.repository.CompanyRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class CompanyService {
    private final CompanyRepository companyRepository;

    public CompanyService(CompanyRepository companyRepository) {
        this.companyRepository = companyRepository;
    }

    @Transactional(readOnly = true)
    public List<Company> listCompanies() {
        return companyRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Company getCompany(Long companyId) {
        if (companyId == null) {
            throw new IllegalArgumentException("Company id is required.");
        }
        return companyRepository.findById(companyId)
                .orElseThrow(() -> new EntityNotFoundException("Company not found."));
    }

    public Company createCompany(String name, String address) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Company name is required.");
        }
        if (address == null || address.isBlank()) {
            throw new IllegalArgumentException("Company address is required.");
        }
        Company company = new Company();
        company.setName(name.trim());
        company.setAddress(address.trim());
        return companyRepository.save(company);
    }

    public Company updateCompany(Long companyId, String name, String address) {
        if (companyId == null) {
            throw new IllegalArgumentException("Company id is required.");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Company name is required.");
        }
        if (address == null || address.isBlank()) {
            throw new IllegalArgumentException("Company address is required.");
        }
        Company company = getCompany(companyId);
        company.setName(name.trim());
        company.setAddress(address.trim());
        return companyRepository.save(company);
    }

    public void deleteCompany(Long companyId) {
        Company company = getCompany(companyId);
        if (!company.getEmployees().isEmpty() || !company.getBuildings().isEmpty()) {
            throw new IllegalStateException("Cannot delete company with employees or buildings.");
        }
        companyRepository.delete(company);
    }
}

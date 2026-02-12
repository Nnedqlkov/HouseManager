package com.example.domoupravitel.service;

import com.example.domoupravitel.model.Apartment;
import com.example.domoupravitel.model.Payment;
import com.example.domoupravitel.repository.ApartmentRepository;
import com.example.domoupravitel.repository.PaymentRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@Transactional
public class PaymentService {
    private final ApartmentRepository apartmentRepository;
    private final PaymentRepository paymentRepository;
    private final FeeService feeService;
    private final FileService fileService;

    public PaymentService(ApartmentRepository apartmentRepository,
                          PaymentRepository paymentRepository,
                          FeeService feeService,
                          FileService fileService) {
        this.apartmentRepository = apartmentRepository;
        this.paymentRepository = paymentRepository;
        this.feeService = feeService;
        this.fileService = fileService;
    }

    public Payment processPayment(Long apartmentId) {
        if (apartmentId == null) {
            throw new IllegalArgumentException("Apartment id is required.");
        }

        Apartment apartment = apartmentRepository.findById(apartmentId)
                .orElseThrow(() -> new EntityNotFoundException("Apartment not found."));
        if (apartment.isPaid()) {
            throw new IllegalStateException("Apartment is already marked as paid.");
        }

        BigDecimal amount = feeService.calculateMonthlyFee(apartmentId);
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalStateException("Calculated payment amount is invalid.");
        }

        if (apartment.getBuilding() == null
                || apartment.getBuilding().getCompany() == null
                || apartment.getBuilding().getEmployee() == null) {
            throw new IllegalStateException("Apartment is missing building, company, or employee information.");
        }

        Payment payment = new Payment();
        payment.setApartment(apartment);
        payment.setAmount(amount);
        payment.setPaymentDate(LocalDateTime.now());

        Payment savedPayment = paymentRepository.saveAndFlush(payment);
        apartment.setPaid(true);
        apartmentRepository.save(apartment);
        fileService.appendPaymentLog(apartment.getBuilding().getCompany(),
                apartment.getBuilding().getEmployee(),
                apartment.getBuilding(),
                apartment,
                amount,
                savedPayment.getPaymentDate());
        return savedPayment;
    }

    @Transactional(readOnly = true)
    public BigDecimal getTotalPaidForCompany(Long companyId) {
        if (companyId == null) {
            throw new IllegalArgumentException("Company id is required.");
        }
        return paymentRepository.sumByCompanyId(companyId);
    }

    @Transactional(readOnly = true)
    public BigDecimal getTotalPaidForBuilding(Long buildingId) {
        if (buildingId == null) {
            throw new IllegalArgumentException("Building id is required.");
        }
        return paymentRepository.sumByBuildingId(buildingId);
    }

    @Transactional(readOnly = true)
    public BigDecimal getTotalPaidForEmployee(Long employeeId) {
        if (employeeId == null) {
            throw new IllegalArgumentException("Employee id is required.");
        }
        return paymentRepository.sumByEmployeeId(employeeId);
    }
}

package com.example.domoupravitel.service;

import com.example.domoupravitel.model.Apartment;
import com.example.domoupravitel.repository.ApartmentRepository;
import com.example.domoupravitel.repository.ResidentRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;

@Service
@Transactional
public class FeeService {
    private static final int ELEVATOR_ELIGIBLE_AGE = 7;

    private final ApartmentRepository apartmentRepository;
    private final ResidentRepository residentRepository;

    public FeeService(ApartmentRepository apartmentRepository,
                      ResidentRepository residentRepository) {
        this.apartmentRepository = apartmentRepository;
        this.residentRepository = residentRepository;
    }

    @Transactional(readOnly = true)
    public BigDecimal calculateMonthlyFee(Long apartmentId) {
        return calculateMonthlyFeeBreakdown(apartmentId).total();
    }

    @Transactional(readOnly = true)
    public FeeBreakdown calculateMonthlyFeeBreakdown(Long apartmentId) {
        if (apartmentId == null) {
            throw new IllegalArgumentException("Apartment id is required.");
        }

        Apartment apartment = apartmentRepository.findById(apartmentId)
                .orElseThrow(() -> new EntityNotFoundException("Apartment not found."));
        if (apartment.getBuilding() == null) {
            throw new IllegalStateException("Apartment is missing building information.");
        }

        long eligibleResidents = residentRepository.countByApartmentIdAndAgeGreaterThanAndUsesElevatorTrue(
                apartmentId,
                ELEVATOR_ELIGIBLE_AGE
        );

        BigDecimal area = BigDecimal.valueOf(apartment.getArea());
        BigDecimal ratePerSqM = BigDecimal.valueOf(apartment.getBuilding().getMaintenanceFeePerSqM());
        BigDecimal areaCharge = area.multiply(ratePerSqM);
        BigDecimal buildingElevatorFee = BigDecimal.valueOf(apartment.getBuilding().getElevatorFeePerPerson());
        BigDecimal elevatorCharge = buildingElevatorFee.multiply(BigDecimal.valueOf(eligibleResidents));
        BigDecimal buildingPetFee = BigDecimal.valueOf(apartment.getBuilding().getPetFee());
        BigDecimal petCharge = apartment.isHasPet() ? buildingPetFee : BigDecimal.ZERO;
        BigDecimal total = areaCharge.add(elevatorCharge).add(petCharge);

        return new FeeBreakdown(
                area,
                ratePerSqM,
                areaCharge,
                eligibleResidents,
                buildingElevatorFee,
                elevatorCharge,
                apartment.isHasPet(),
                buildingPetFee,
                petCharge,
                total
        );
    }

    public record FeeBreakdown(BigDecimal area,
                               BigDecimal ratePerSqM,
                               BigDecimal areaCharge,
                               long eligibleResidents,
                               BigDecimal elevatorFee,
                               BigDecimal elevatorCharge,
                               boolean hasPet,
                               BigDecimal petFee,
                               BigDecimal petCharge,
                               BigDecimal total) {
    }
}

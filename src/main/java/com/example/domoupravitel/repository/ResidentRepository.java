package com.example.domoupravitel.repository;

import com.example.domoupravitel.model.Resident;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ResidentRepository extends JpaRepository<Resident, Long> {
    long countByApartmentIdAndAgeGreaterThanAndUsesElevatorTrue(Long apartmentId, int age);

    List<Resident> findByApartmentId(Long apartmentId);

    List<Resident> findByApartmentId(Long apartmentId, Sort sort);

    List<Resident> findByApartmentIdAndNameContainingIgnoreCase(Long apartmentId, String name, Sort sort);

    List<Resident> findByApartmentIdAndAgeBetween(Long apartmentId, int minAge, int maxAge, Sort sort);

    List<Resident> findByApartmentIdAndNameContainingIgnoreCaseAndAgeBetween(Long apartmentId,
                                                                             String name,
                                                                             int minAge,
                                                                             int maxAge,
                                                                             Sort sort);

    List<Resident> findByApartmentBuildingId(Long buildingId, Sort sort);
}

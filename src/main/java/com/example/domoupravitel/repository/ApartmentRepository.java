package com.example.domoupravitel.repository;

import com.example.domoupravitel.model.Apartment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ApartmentRepository extends JpaRepository<Apartment, Long> {
    List<Apartment> findByBuildingId(Long buildingId);

    List<Apartment> findByBuildingCompanyIdAndPaidFalse(Long companyId);

    List<Apartment> findByBuildingIdAndPaidFalse(Long buildingId);

    List<Apartment> findByBuildingEmployeeIdAndPaidFalse(Long employeeId);

    @Modifying
    @Query("update Apartment a set a.paid = false")
    int resetPaidStatus();
}

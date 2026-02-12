package com.example.domoupravitel.repository;

import com.example.domoupravitel.model.Building;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface BuildingRepository extends JpaRepository<Building, Long> {
    List<Building> findByCompanyId(Long companyId);

    List<Building> findByEmployeeId(Long employeeId);

    List<Building> findByAddressContainingIgnoreCase(String address);

    long countByEmployeeId(Long employeeId);

    @Query("select coalesce(sum(b.totalArea), 0) from Building b")
    Double sumTotalArea();
}

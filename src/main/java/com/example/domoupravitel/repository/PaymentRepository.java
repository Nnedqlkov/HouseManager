package com.example.domoupravitel.repository;

import com.example.domoupravitel.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.apartment.building.company.id = :companyId")
    BigDecimal sumByCompanyId(@Param("companyId") Long companyId);

    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.apartment.building.id = :buildingId")
    BigDecimal sumByBuildingId(@Param("buildingId") Long buildingId);

    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.apartment.building.employee.id = :employeeId")
    BigDecimal sumByEmployeeId(@Param("employeeId") Long employeeId);
}

package com.example.domoupravitel.repository;

import com.example.domoupravitel.model.Company;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface CompanyRepository extends JpaRepository<Company, Long> {
    @Query("select c from Company c left join Payment p on p.apartment.building.company = c " +
            "group by c order by coalesce(sum(p.amount), 0) desc")
    List<Company> findAllOrderByTotalRevenueDesc();
}

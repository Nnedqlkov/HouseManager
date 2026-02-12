package com.example.domoupravitel.repository;

import com.example.domoupravitel.model.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    List<Employee> findByCompanyId(Long companyId);

    List<Employee> findAllByOrderByNameAsc();

    @Query("select e from Employee e left join Building b on b.employee = e " +
            "group by e order by count(b) desc")
    List<Employee> findAllOrderByBuildingCountDesc();
}

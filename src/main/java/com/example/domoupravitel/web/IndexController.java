package com.example.domoupravitel.web;

import com.example.domoupravitel.repository.ApartmentRepository;
import com.example.domoupravitel.repository.BuildingRepository;
import com.example.domoupravitel.repository.CompanyRepository;
import com.example.domoupravitel.repository.EmployeeRepository;
import com.example.domoupravitel.repository.ResidentRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class IndexController {
    private final CompanyRepository companyRepository;
    private final EmployeeRepository employeeRepository;
    private final BuildingRepository buildingRepository;
    private final ApartmentRepository apartmentRepository;
    private final ResidentRepository residentRepository;

    public IndexController(CompanyRepository companyRepository,
                           EmployeeRepository employeeRepository,
                           BuildingRepository buildingRepository,
                           ApartmentRepository apartmentRepository,
                           ResidentRepository residentRepository) {
        this.companyRepository = companyRepository;
        this.employeeRepository = employeeRepository;
        this.buildingRepository = buildingRepository;
        this.apartmentRepository = apartmentRepository;
        this.residentRepository = residentRepository;
    }

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("companyCount", companyRepository.count());
        model.addAttribute("employeeCount", employeeRepository.count());
        model.addAttribute("buildingCount", buildingRepository.count());
        model.addAttribute("apartmentCount", apartmentRepository.count());
        model.addAttribute("residentCount", residentRepository.count());
        Double totalArea = buildingRepository.sumTotalArea();
        model.addAttribute("totalManagedArea", totalArea == null ? 0.0 : totalArea);
        return "index";
    }
}

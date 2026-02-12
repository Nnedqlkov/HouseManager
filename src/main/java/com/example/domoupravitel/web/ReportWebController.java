package com.example.domoupravitel.web;

import com.example.domoupravitel.model.Building;
import com.example.domoupravitel.model.Company;
import com.example.domoupravitel.model.Employee;
import com.example.domoupravitel.repository.BuildingRepository;
import com.example.domoupravitel.repository.CompanyRepository;
import com.example.domoupravitel.repository.EmployeeRepository;
import com.example.domoupravitel.service.PaymentService;
import com.example.domoupravitel.service.ReportService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Controller
public class ReportWebController {
    private final CompanyRepository companyRepository;
    private final BuildingRepository buildingRepository;
    private final EmployeeRepository employeeRepository;
    private final PaymentService paymentService;
    private final ReportService reportService;

    public ReportWebController(CompanyRepository companyRepository,
                               BuildingRepository buildingRepository,
                               EmployeeRepository employeeRepository,
                               PaymentService paymentService,
                               ReportService reportService) {
        this.companyRepository = companyRepository;
        this.buildingRepository = buildingRepository;
        this.employeeRepository = employeeRepository;
        this.paymentService = paymentService;
        this.reportService = reportService;
    }

    @GetMapping("/reports")
    public String reports(Model model) {
        List<CompanyReportRow> companyRows = new ArrayList<>();
        for (Company company : companyRepository.findAll()) {
            BigDecimal paid = paymentService.getTotalPaidForCompany(company.getId());
            BigDecimal due = reportService.getTotalDueForCompany(company.getId());
            companyRows.add(new CompanyReportRow(company, paid, due));
        }

        List<BuildingReportRow> buildingRows = new ArrayList<>();
        for (Building building : buildingRepository.findAll()) {
            BigDecimal paid = paymentService.getTotalPaidForBuilding(building.getId());
            BigDecimal due = reportService.getTotalDueForBuilding(building.getId());
            buildingRows.add(new BuildingReportRow(building, paid, due));
        }

        List<EmployeeReportRow> employeeRows = new ArrayList<>();
        for (Employee employee : employeeRepository.findAll()) {
            BigDecimal paid = paymentService.getTotalPaidForEmployee(employee.getId());
            BigDecimal due = reportService.getTotalDueForEmployee(employee.getId());
            employeeRows.add(new EmployeeReportRow(employee, paid, due));
        }

        model.addAttribute("companyRows", companyRows);
        model.addAttribute("buildingRows", buildingRows);
        model.addAttribute("employeeRows", employeeRows);
        return "reports";
    }

    public record CompanyReportRow(Company company, BigDecimal totalPaid, BigDecimal totalDue) {
    }

    public record BuildingReportRow(Building building, BigDecimal totalPaid, BigDecimal totalDue) {
    }

    public record EmployeeReportRow(Employee employee, BigDecimal totalPaid, BigDecimal totalDue) {
    }
}

package com.example.domoupravitel.web;

import com.example.domoupravitel.model.Company;
import com.example.domoupravitel.repository.CompanyRepository;
import com.example.domoupravitel.repository.EmployeeRepository;
import com.example.domoupravitel.service.CompanyService;
import com.example.domoupravitel.service.BuildingService;
import com.example.domoupravitel.service.PaymentService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class CompanyWebController {
    private final CompanyService companyService;
    private final CompanyRepository companyRepository;
    private final EmployeeRepository employeeRepository;
    private final BuildingService buildingService;
    private final PaymentService paymentService;

    public CompanyWebController(CompanyService companyService,
                                CompanyRepository companyRepository,
                                EmployeeRepository employeeRepository,
                                BuildingService buildingService,
                                PaymentService paymentService) {
        this.companyService = companyService;
        this.companyRepository = companyRepository;
        this.employeeRepository = employeeRepository;
        this.buildingService = buildingService;
        this.paymentService = paymentService;
    }

    @GetMapping("/companies")
    public String listCompanies(@RequestParam(name = "sort", required = false) String sort,
                                Model model) {
        List<Company> companies;
        if ("revenue".equalsIgnoreCase(sort)) {
            companies = companyRepository.findAllOrderByTotalRevenueDesc();
        } else if ("name".equalsIgnoreCase(sort)) {
            companies = companyRepository.findAll(Sort.by("name"));
        } else {
            companies = companyRepository.findAll();
        }
        List<CompanyRow> rows = companies.stream()
                .map(company -> new CompanyRow(
                        company,
                        paymentService.getTotalPaidForCompany(company.getId())
                ))
                .toList();
        model.addAttribute("companies", rows);
        model.addAttribute("selectedSort", sort == null ? "" : sort);
        return "companies";
    }

    @GetMapping("/companies/{id}")
    public String companyDetails(@PathVariable("id") Long companyId, Model model) {
        Company company = companyService.getCompany(companyId);
        model.addAttribute("company", company);
        model.addAttribute("employees", employeeRepository.findByCompanyId(companyId));
        model.addAttribute("monthlyRevenue", buildingService.calculateCompanyMonthlyRevenue(companyId));
        return "company-details";
    }

    @GetMapping("/companies/{id}/edit")
    public String showEditCompany(@PathVariable("id") Long companyId, Model model) {
        Company company = companyService.getCompany(companyId);
        CompanyForm form = new CompanyForm();
        form.setName(company.getName());
        form.setAddress(company.getAddress());
        model.addAttribute("company", company);
        model.addAttribute("companyForm", form);
        return "edit-company";
    }

    @PostMapping("/companies/{id}/edit")
    public String editCompany(@PathVariable("id") Long companyId,
                              @ModelAttribute("companyForm") CompanyForm form,
                              RedirectAttributes redirectAttributes,
                              Model model) {
        try {
            companyService.updateCompany(companyId, form.getName(), form.getAddress());
            redirectAttributes.addFlashAttribute("success", "Company updated.");
            return "redirect:/companies/" + companyId;
        } catch (RuntimeException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("company", companyService.getCompany(companyId));
            return "edit-company";
        }
    }

    @PostMapping("/companies/{id}/delete")
    public String deleteCompany(@PathVariable("id") Long companyId, RedirectAttributes redirectAttributes) {
        try {
            companyService.deleteCompany(companyId);
            redirectAttributes.addFlashAttribute("success", "Company deleted.");
            return "redirect:/companies";
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/companies/" + companyId;
        }
    }

    @GetMapping("/companies/add")
    public String showAddCompany(Model model) {
        model.addAttribute("companyForm", new CompanyForm());
        return "add-company";
    }

    @PostMapping("/companies/add")
    public String addCompany(@ModelAttribute("companyForm") CompanyForm form,
                             RedirectAttributes redirectAttributes,
                             Model model) {
        try {
            companyService.createCompany(form.getName(), form.getAddress());
            redirectAttributes.addFlashAttribute("success", "Company added.");
            return "redirect:/companies";
        } catch (RuntimeException ex) {
            model.addAttribute("error", ex.getMessage());
            return "add-company";
        }
    }

    public static class CompanyForm {
        private String name;
        private String address;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getAddress() {
            return address;
        }

        public void setAddress(String address) {
            this.address = address;
        }
    }

    public record CompanyRow(Company company, java.math.BigDecimal totalRevenue) {
    }
}

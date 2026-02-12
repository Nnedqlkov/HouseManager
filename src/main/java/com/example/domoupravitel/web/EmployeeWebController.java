package com.example.domoupravitel.web;

import com.example.domoupravitel.model.Company;
import com.example.domoupravitel.model.Employee;
import com.example.domoupravitel.repository.BuildingRepository;
import com.example.domoupravitel.repository.CompanyRepository;
import com.example.domoupravitel.repository.EmployeeRepository;
import com.example.domoupravitel.service.EmployeeService;
import com.example.domoupravitel.service.BuildingService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Controller
public class EmployeeWebController {
    private final EmployeeRepository employeeRepository;
    private final BuildingRepository buildingRepository;
    private final EmployeeService employeeService;
    private final CompanyRepository companyRepository;
    private final BuildingService buildingService;

    public EmployeeWebController(EmployeeRepository employeeRepository,
                                 BuildingRepository buildingRepository,
                                 EmployeeService employeeService,
                                 CompanyRepository companyRepository,
                                 BuildingService buildingService) {
        this.employeeRepository = employeeRepository;
        this.buildingRepository = buildingRepository;
        this.employeeService = employeeService;
        this.companyRepository = companyRepository;
        this.buildingService = buildingService;
    }

    @GetMapping("/employees")
    public String listEmployees(@RequestParam(name = "companyId", required = false) Long companyId,
                                @RequestParam(name = "sort", required = false, defaultValue = "name") String sort,
                                Model model) {
        List<Employee> employees;
        if (companyId == null) {
            if ("buildingCount".equalsIgnoreCase(sort)) {
                employees = employeeRepository.findAllOrderByBuildingCountDesc();
            } else if ("name".equalsIgnoreCase(sort)) {
                employees = employeeRepository.findAllByOrderByNameAsc();
            } else {
                employees = employeeRepository.findAll();
            }
        } else {
            employees = employeeRepository.findByCompanyId(companyId);
            if ("name".equalsIgnoreCase(sort)) {
                employees = employees.stream()
                        .sorted(Comparator.comparing(Employee::getName, String.CASE_INSENSITIVE_ORDER))
                        .toList();
            }
        }
        List<EmployeeRow> rows = new ArrayList<>(employees.size());
        for (Employee employee : employees) {
            long count = employee.getId() == null ? 0 : buildingRepository.countByEmployeeId(employee.getId());
            rows.add(new EmployeeRow(employee.getId(), employee.getName(), count));
        }
        if (companyId != null && "buildingCount".equalsIgnoreCase(sort)) {
            rows = rows.stream()
                    .sorted(Comparator.comparingLong(EmployeeRow::buildingCount).reversed()
                            .thenComparing(EmployeeRow::name, String.CASE_INSENSITIVE_ORDER))
                    .toList();
        }
        model.addAttribute("employees", rows);
        model.addAttribute("companies", companyRepository.findAll());
        model.addAttribute("selectedCompanyId", companyId);
        model.addAttribute("selectedSort", sort);
        return "employees";
    }

    @GetMapping("/employees/add")
    public String showAddEmployee(Model model) {
        model.addAttribute("employeeForm", new EmployeeForm());
        model.addAttribute("companies", companyRepository.findAll());
        return "add-employee";
    }

    @PostMapping("/employees/add")
    public String addEmployee(@ModelAttribute("employeeForm") EmployeeForm form,
                              RedirectAttributes redirectAttributes,
                              Model model) {
        try {
            Company company = companyRepository.findById(form.getCompanyId())
                    .orElseThrow(() -> new EntityNotFoundException("Company not found."));
            Employee employee = new Employee();
            employee.setName(form.getName());
            employee.setCompany(company);
            employeeRepository.save(employee);
            redirectAttributes.addFlashAttribute("success", "Employee added.");
            return "redirect:/employees";
        } catch (RuntimeException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("companies", companyRepository.findAll());
            return "add-employee";
        }
    }

    @GetMapping("/employees/{id}")
    public String employeeDetails(@PathVariable("id") Long employeeId, Model model) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found."));
        model.addAttribute("employee", employee);
        model.addAttribute("buildings", buildingRepository.findByEmployeeId(employeeId));
        model.addAttribute("monthlyRevenue", buildingService.calculateEmployeeMonthlyRevenue(employeeId));
        return "employee-details";
    }

    @GetMapping("/employees/{id}/edit")
    public String showEditEmployee(@PathVariable("id") Long employeeId, Model model) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found."));
        EmployeeForm form = new EmployeeForm();
        form.setName(employee.getName());
        model.addAttribute("employee", employee);
        model.addAttribute("employeeForm", form);
        return "edit-employee";
    }

    @PostMapping("/employees/{id}/edit")
    public String editEmployee(@PathVariable("id") Long employeeId,
                               @ModelAttribute("employeeForm") EmployeeForm form,
                               RedirectAttributes redirectAttributes,
                               Model model) {
        try {
            Employee employee = employeeRepository.findById(employeeId)
                    .orElseThrow(() -> new EntityNotFoundException("Employee not found."));
            employee.setName(form.getName());
            employeeRepository.save(employee);
            redirectAttributes.addFlashAttribute("success", "Employee updated.");
            return "redirect:/employees/" + employeeId;
        } catch (RuntimeException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("employee", employeeRepository.findById(employeeId)
                    .orElseThrow(() -> new EntityNotFoundException("Employee not found.")));
            return "edit-employee";
        }
    }



    @PostMapping("/employees/release/{id}")
    public String releaseEmployee(@PathVariable("id") Long employeeId, RedirectAttributes redirectAttributes) {
        try {
            employeeService.releaseEmployee(employeeId);
            redirectAttributes.addFlashAttribute("success", "Employee released.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/employees";
    }

    public record EmployeeRow(Long id, String name, long buildingCount) {
    }

    public static class EmployeeForm {
        private String name;
        private Long companyId;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public Long getCompanyId() {
            return companyId;
        }

        public void setCompanyId(Long companyId) {
            this.companyId = companyId;
        }
    }
}

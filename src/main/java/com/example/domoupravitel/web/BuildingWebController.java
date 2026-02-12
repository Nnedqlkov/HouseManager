package com.example.domoupravitel.web;

import com.example.domoupravitel.model.Building;
import com.example.domoupravitel.model.Company;
import com.example.domoupravitel.repository.ApartmentRepository;
import com.example.domoupravitel.repository.BuildingRepository;
import com.example.domoupravitel.repository.CompanyRepository;
import com.example.domoupravitel.repository.EmployeeRepository;
import com.example.domoupravitel.repository.ResidentRepository;
import com.example.domoupravitel.service.BuildingService;
import jakarta.persistence.EntityNotFoundException;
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
public class BuildingWebController {
    private final BuildingService buildingService;
    private final CompanyRepository companyRepository;
    private final EmployeeRepository employeeRepository;
    private final BuildingRepository buildingRepository;
    private final ApartmentRepository apartmentRepository;
    private final ResidentRepository residentRepository;

    public BuildingWebController(BuildingService buildingService,
                                 CompanyRepository companyRepository,
                                 EmployeeRepository employeeRepository,
                                 BuildingRepository buildingRepository,
                                 ApartmentRepository apartmentRepository,
                                 ResidentRepository residentRepository) {
        this.buildingService = buildingService;
        this.companyRepository = companyRepository;
        this.employeeRepository = employeeRepository;
        this.buildingRepository = buildingRepository;
        this.apartmentRepository = apartmentRepository;
        this.residentRepository = residentRepository;
    }

    @GetMapping("/buildings")
    public String listBuildings(@RequestParam(name = "q", required = false) String query, Model model) {
        List<Building> buildings;
        if (query == null || query.isBlank()) {
            buildings = buildingRepository.findAll();
        } else {
            buildings = buildingRepository.findByAddressContainingIgnoreCase(query.trim());
        }
        model.addAttribute("buildings", buildings);
        model.addAttribute("query", query == null ? "" : query);
        return "buildings";
    }

    @GetMapping("/buildings/{id}")
    public String buildingDetails(@PathVariable("id") Long buildingId, Model model) {
        Building building = buildingRepository.findById(buildingId)
                .orElseThrow(() -> new EntityNotFoundException("Building not found."));
        model.addAttribute("building", building);
        model.addAttribute("apartments", apartmentRepository.findByBuildingId(buildingId));
        model.addAttribute("residents", residentRepository.findByApartmentBuildingId(
                buildingId,
                Sort.by("apartment.apartmentNumber").and(Sort.by("name"))
        ));
        return "building-details";
    }

    @GetMapping("/buildings/{id}/edit")
    public String showEditBuilding(@PathVariable("id") Long buildingId, Model model) {
        Building building = buildingRepository.findById(buildingId)
                .orElseThrow(() -> new EntityNotFoundException("Building not found."));
        BuildingForm form = new BuildingForm();
        form.setAddress(building.getAddress());
        form.setNumberOfFloors(building.getNumberOfFloors());
        form.setTotalArea(building.getTotalArea());
        form.setCommonPartsArea(building.getCommonPartsArea());
        form.setMaintenanceFeePerSqM(building.getMaintenanceFeePerSqM());
        form.setRepairFundPerSqM(building.getRepairFundPerSqM());
        form.setElevatorFeePerPerson(building.getElevatorFeePerPerson());
        form.setPetFee(building.getPetFee());
        model.addAttribute("building", building);
        model.addAttribute("buildingForm", form);
        return "edit-building";
    }

    @PostMapping("/buildings/{id}/edit")
    public String editBuilding(@PathVariable("id") Long buildingId,
                               @ModelAttribute("buildingForm") BuildingForm form,
                               RedirectAttributes redirectAttributes,
                               Model model) {
        try {
            Building building = buildingRepository.findById(buildingId)
                    .orElseThrow(() -> new EntityNotFoundException("Building not found."));
            building.setAddress(form.getAddress());
            building.setNumberOfFloors(form.getNumberOfFloors());
            building.setTotalArea(form.getTotalArea());
            building.setCommonPartsArea(form.getCommonPartsArea());
            building.setMaintenanceFeePerSqM(form.getMaintenanceFeePerSqM());
            building.setRepairFundPerSqM(form.getRepairFundPerSqM());
            building.setElevatorFeePerPerson(form.getElevatorFeePerPerson());
            building.setPetFee(form.getPetFee());
            buildingRepository.save(building);
            redirectAttributes.addFlashAttribute("success", "Building updated.");
            return "redirect:/buildings/" + buildingId;
        } catch (RuntimeException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("building", buildingRepository.findById(buildingId)
                    .orElseThrow(() -> new EntityNotFoundException("Building not found.")));
            return "edit-building";
        }
    }

    @PostMapping("/buildings/{id}/delete")
    public String deleteBuilding(@PathVariable("id") Long buildingId, RedirectAttributes redirectAttributes) {
        try {
            Building building = buildingRepository.findById(buildingId)
                    .orElseThrow(() -> new EntityNotFoundException("Building not found."));
            apartmentRepository.findByBuildingId(buildingId).forEach(apartment -> {
                residentRepository.findByApartmentId(apartment.getId()).forEach(resident -> {
                    resident.setApartment(null);
                    residentRepository.save(resident);
                });
            });
            buildingRepository.delete(building);
            redirectAttributes.addFlashAttribute("success", "Building deleted.");
            return "redirect:/buildings";
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/buildings/" + buildingId;
        }
    }

    @GetMapping("/buildings/add")
    public String showAddForm(Model model) {
        model.addAttribute("buildingForm", new BuildingForm());
        model.addAttribute("companies", companyRepository.findAll());
        model.addAttribute("employees", employeeRepository.findAll());
        return "add-building";
    }

    @PostMapping("/buildings/add")
    public String addBuilding(@ModelAttribute("buildingForm") BuildingForm form,
                              RedirectAttributes redirectAttributes,
                              Model model) {
        try {
            Building building = new Building();
            building.setAddress(form.getAddress());
            building.setNumberOfFloors(form.getNumberOfFloors());
            building.setTotalArea(form.getTotalArea());
            building.setCommonPartsArea(form.getCommonPartsArea());
            building.setMaintenanceFeePerSqM(form.getMaintenanceFeePerSqM());
            building.setRepairFundPerSqM(form.getRepairFundPerSqM());
            building.setElevatorFeePerPerson(form.getElevatorFeePerPerson());
            building.setPetFee(form.getPetFee());

            Company company = companyRepository.findById(form.getCompanyId())
                    .orElseThrow(() -> new EntityNotFoundException("Company not found."));
            building.setCompany(company);

            buildingService.addBuilding(building, form.getEmployeeId());
            redirectAttributes.addFlashAttribute("success", "Building added.");
            return "redirect:/buildings/add";
        } catch (RuntimeException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("companies", companyRepository.findAll());
            model.addAttribute("employees", employeeRepository.findAll());
            return "add-building";
        }
    }

    public static class BuildingForm {
        private String address;
        private int numberOfFloors;
        private double totalArea;
        private double commonPartsArea;
        private double maintenanceFeePerSqM;
        private double repairFundPerSqM;
        private double elevatorFeePerPerson;
        private double petFee;
        private Long companyId;
        private Long employeeId;

        public String getAddress() {
            return address;
        }

        public void setAddress(String address) {
            this.address = address;
        }

        public int getNumberOfFloors() {
            return numberOfFloors;
        }

        public void setNumberOfFloors(int numberOfFloors) {
            this.numberOfFloors = numberOfFloors;
        }

        public double getTotalArea() {
            return totalArea;
        }

        public void setTotalArea(double totalArea) {
            this.totalArea = totalArea;
        }

        public double getCommonPartsArea() {
            return commonPartsArea;
        }

        public void setCommonPartsArea(double commonPartsArea) {
            this.commonPartsArea = commonPartsArea;
        }

        public double getMaintenanceFeePerSqM() {
            return maintenanceFeePerSqM;
        }

        public void setMaintenanceFeePerSqM(double maintenanceFeePerSqM) {
            this.maintenanceFeePerSqM = maintenanceFeePerSqM;
        }

        public double getRepairFundPerSqM() {
            return repairFundPerSqM;
        }

        public void setRepairFundPerSqM(double repairFundPerSqM) {
            this.repairFundPerSqM = repairFundPerSqM;
        }

        public double getElevatorFeePerPerson() {
            return elevatorFeePerPerson;
        }

        public void setElevatorFeePerPerson(double elevatorFeePerPerson) {
            this.elevatorFeePerPerson = elevatorFeePerPerson;
        }

        public double getPetFee() {
            return petFee;
        }

        public void setPetFee(double petFee) {
            this.petFee = petFee;
        }

        public Long getCompanyId() {
            return companyId;
        }

        public void setCompanyId(Long companyId) {
            this.companyId = companyId;
        }

        public Long getEmployeeId() {
            return employeeId;
        }

        public void setEmployeeId(Long employeeId) {
            this.employeeId = employeeId;
        }
    }
}

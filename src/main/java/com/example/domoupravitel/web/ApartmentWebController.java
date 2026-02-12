package com.example.domoupravitel.web;

import com.example.domoupravitel.model.Apartment;
import com.example.domoupravitel.model.Building;
import com.example.domoupravitel.model.Owner;
import com.example.domoupravitel.model.Resident;
import com.example.domoupravitel.repository.ApartmentRepository;
import com.example.domoupravitel.repository.BuildingRepository;
import com.example.domoupravitel.repository.OwnerRepository;
import com.example.domoupravitel.repository.ResidentRepository;
import com.example.domoupravitel.service.FeeService;
import com.example.domoupravitel.service.PaymentService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.List;

@Controller
public class ApartmentWebController {
    private final ApartmentRepository apartmentRepository;
    private final ResidentRepository residentRepository;
    private final BuildingRepository buildingRepository;
    private final OwnerRepository ownerRepository;
    private final FeeService feeService;
    private final PaymentService paymentService;

    public ApartmentWebController(ApartmentRepository apartmentRepository,
                                  ResidentRepository residentRepository,
                                  BuildingRepository buildingRepository,
                                  OwnerRepository ownerRepository,
                                  FeeService feeService,
                                  PaymentService paymentService) {
        this.apartmentRepository = apartmentRepository;
        this.residentRepository = residentRepository;
        this.buildingRepository = buildingRepository;
        this.ownerRepository = ownerRepository;
        this.feeService = feeService;
        this.paymentService = paymentService;
    }

    @GetMapping("/buildings/{buildingId}/apartments/add")
    public String showAddApartment(@PathVariable("buildingId") Long buildingId, Model model) {
        Building building = buildingRepository.findById(buildingId)
                .orElseThrow(() -> new EntityNotFoundException("Building not found."));
        ApartmentForm form = new ApartmentForm();
        form.ensureResidentSlots(3);
        model.addAttribute("building", building);
        model.addAttribute("apartmentForm", form);
        return "add-apartment";
    }

    @PostMapping("/buildings/{buildingId}/apartments/add")
    public String addApartment(@PathVariable("buildingId") Long buildingId,
                               @ModelAttribute("apartmentForm") ApartmentForm form,
                               RedirectAttributes redirectAttributes,
                               Model model) {
        try {
            Building building = buildingRepository.findById(buildingId)
                    .orElseThrow(() -> new EntityNotFoundException("Building not found."));
            Owner owner = new Owner();
            owner.setName(form.getOwnerName());
            owner.setAge(form.getOwnerAge());
            owner.setUsesElevator(form.isOwnerUsesElevator());
            owner = ownerRepository.save(owner);

            Apartment apartment = new Apartment();
            apartment.setApartmentNumber(form.getApartmentNumber());
            apartment.setFloor(form.getFloor());
            apartment.setArea(form.getArea());
            apartment.setHasPet(form.isHasPet());
            apartment.setBuilding(building);
            apartment.setOwner(owner);
            apartmentRepository.save(apartment);

            owner.setApartment(apartment);
            ownerRepository.save(owner);

            if (form.getResidents() != null) {
                for (ResidentForm residentForm : form.getResidents()) {
                    if (residentForm == null) {
                        continue;
                    }
                    String name = residentForm.getName();
                    if (name == null || name.isBlank()) {
                        continue;
                    }
                    Resident resident = new Resident();
                    resident.setName(name.trim());
                    resident.setAge(residentForm.getAge());
                    resident.setUsesElevator(residentForm.isUsesElevator());
                    resident.setApartment(apartment);
                    residentRepository.save(resident);
                }
            }
            redirectAttributes.addFlashAttribute("success", "Apartment added.");
            return "redirect:/buildings/" + buildingId;
        } catch (RuntimeException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("building", buildingRepository.findById(buildingId)
                    .orElseThrow(() -> new EntityNotFoundException("Building not found.")));
            return "add-apartment";
        }
    }

    @GetMapping("/apartments/{id}")
    public String apartmentDetails(@PathVariable("id") Long apartmentId,
                                   @RequestParam(name = "nameFilter", required = false) String nameFilter,
                                   @RequestParam(name = "minAge", required = false) Integer minAge,
                                   @RequestParam(name = "maxAge", required = false) Integer maxAge,
                                   @RequestParam(name = "sort", required = false, defaultValue = "name") String sort,
                                   Model model) {
        Apartment apartment = apartmentRepository.findById(apartmentId)
                .orElseThrow(() -> new EntityNotFoundException("Apartment not found."));
        model.addAttribute("apartment", apartment);
        Sort residentSort = "age".equalsIgnoreCase(sort) ? Sort.by("age") : Sort.by("name");
        String trimmedName = nameFilter == null ? null : nameFilter.trim();
        boolean hasName = trimmedName != null && !trimmedName.isBlank();
        boolean hasAgeRange = minAge != null || maxAge != null;
        List<Resident> residents;
        if (hasName && hasAgeRange) {
            int effectiveMin = minAge == null ? 0 : minAge;
            int effectiveMax = maxAge == null ? Integer.MAX_VALUE : maxAge;
            residents = residentRepository.findByApartmentIdAndNameContainingIgnoreCaseAndAgeBetween(
                    apartmentId,
                    trimmedName,
                    effectiveMin,
                    effectiveMax,
                    residentSort
            );
        } else if (hasName) {
            residents = residentRepository.findByApartmentIdAndNameContainingIgnoreCase(
                    apartmentId,
                    trimmedName,
                    residentSort
            );
        } else if (hasAgeRange) {
            int effectiveMin = minAge == null ? 0 : minAge;
            int effectiveMax = maxAge == null ? Integer.MAX_VALUE : maxAge;
            residents = residentRepository.findByApartmentIdAndAgeBetween(
                    apartmentId,
                    effectiveMin,
                    effectiveMax,
                    residentSort
            );
        } else {
            residents = residentRepository.findByApartmentId(apartmentId, residentSort);
        }
        List<ResidentRow> rows = new ArrayList<>(residents.size());
        for (Resident resident : residents) {
            rows.add(new ResidentRow(
                    resident.getId(),
                    resident.getName(),
                    resident.getAge(),
                    resident.isUsesElevator(),
                    resident instanceof Owner
            ));
        }
        model.addAttribute("residents", rows);
        model.addAttribute("selectedSort", sort);
        model.addAttribute("nameFilter", hasName ? trimmedName : "");
        model.addAttribute("minAge", minAge);
        model.addAttribute("maxAge", maxAge);
        model.addAttribute("breakdown", feeService.calculateMonthlyFeeBreakdown(apartmentId));
        return "apartment-details";
    }

    @GetMapping("/apartments/{id}/edit")
    public String showEditApartment(@PathVariable("id") Long apartmentId, Model model) {
        Apartment apartment = apartmentRepository.findById(apartmentId)
                .orElseThrow(() -> new EntityNotFoundException("Apartment not found."));
        ApartmentForm form = new ApartmentForm();
        form.setApartmentNumber(apartment.getApartmentNumber());
        form.setFloor(apartment.getFloor());
        form.setArea(apartment.getArea());
        form.setHasPet(apartment.isHasPet());
        if (apartment.getOwner() != null) {
            form.setOwnerName(apartment.getOwner().getName());
            form.setOwnerAge(apartment.getOwner().getAge());
            form.setOwnerUsesElevator(apartment.getOwner().isUsesElevator());
        }
        model.addAttribute("apartment", apartment);
        model.addAttribute("apartmentForm", form);
        return "edit-apartment";
    }

    @PostMapping("/apartments/{id}/edit")
    public String editApartment(@PathVariable("id") Long apartmentId,
                                @ModelAttribute("apartmentForm") ApartmentForm form,
                                RedirectAttributes redirectAttributes,
                                Model model) {
        try {
            Apartment apartment = apartmentRepository.findById(apartmentId)
                    .orElseThrow(() -> new EntityNotFoundException("Apartment not found."));
            apartment.setApartmentNumber(form.getApartmentNumber());
            apartment.setFloor(form.getFloor());
            apartment.setArea(form.getArea());
            apartment.setHasPet(form.isHasPet());

            Owner owner = apartment.getOwner();
            if (owner == null) {
                owner = new Owner();
            }
            owner.setName(form.getOwnerName());
            owner.setAge(form.getOwnerAge());
            owner.setUsesElevator(form.isOwnerUsesElevator());
            owner.setApartment(apartment);
            owner = ownerRepository.save(owner);
            apartment.setOwner(owner);

            apartmentRepository.save(apartment);
            redirectAttributes.addFlashAttribute("success", "Apartment updated.");
            return "redirect:/apartments/" + apartmentId;
        } catch (RuntimeException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("apartment", apartmentRepository.findById(apartmentId)
                    .orElseThrow(() -> new EntityNotFoundException("Apartment not found.")));
            return "edit-apartment";
        }
    }

    @PostMapping("/apartments/{id}/delete")
    public String deleteApartment(@PathVariable("id") Long apartmentId, RedirectAttributes redirectAttributes) {
        try {
            Apartment apartment = apartmentRepository.findById(apartmentId)
                    .orElseThrow(() -> new EntityNotFoundException("Apartment not found."));
            Owner owner = apartment.getOwner();
            if (owner != null) {
                owner.setApartment(null);
                ownerRepository.save(owner);
            }
            List<Resident> residents = residentRepository.findByApartmentId(apartmentId);
            for (Resident resident : residents) {
                if (resident instanceof Owner) {
                    continue;
                }
                resident.setApartment(null);
                residentRepository.save(resident);
            }
            apartmentRepository.delete(apartment);
            redirectAttributes.addFlashAttribute("success", "Apartment deleted.");
            return "redirect:/buildings/" + apartment.getBuilding().getId();
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/apartments/" + apartmentId;
        }
    }

    @PostMapping("/apartments/{id}/pay")
    public String payApartment(@PathVariable("id") Long apartmentId, RedirectAttributes redirectAttributes) {
        try {
            paymentService.processPayment(apartmentId);
            redirectAttributes.addFlashAttribute("success", "Payment recorded in database and exported to file.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/apartments/" + apartmentId;
    }

    @GetMapping("/apartments/{id}/residents/add")
    public String showAddResident(@PathVariable("id") Long apartmentId, Model model) {
        Apartment apartment = apartmentRepository.findById(apartmentId)
                .orElseThrow(() -> new EntityNotFoundException("Apartment not found."));
        model.addAttribute("apartment", apartment);
        model.addAttribute("residentForm", new ResidentForm());
        return "add-resident";
    }

    @PostMapping("/apartments/{id}/residents/add")
    public String addResident(@PathVariable("id") Long apartmentId,
                              @ModelAttribute("residentForm") ResidentForm form,
                              RedirectAttributes redirectAttributes,
                              Model model) {
        try {
            Apartment apartment = apartmentRepository.findById(apartmentId)
                    .orElseThrow(() -> new EntityNotFoundException("Apartment not found."));
            Resident resident = new Resident();
            resident.setName(form.getName());
            resident.setAge(form.getAge());
            resident.setUsesElevator(form.isUsesElevator());
            resident.setApartment(apartment);
            residentRepository.save(resident);
            redirectAttributes.addFlashAttribute("success", "Resident added.");
            return "redirect:/apartments/" + apartmentId;
        } catch (RuntimeException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("apartment", apartmentRepository.findById(apartmentId)
                    .orElseThrow(() -> new EntityNotFoundException("Apartment not found.")));
            return "add-resident";
        }
    }

    @GetMapping("/apartments/{apartmentId}/residents/{residentId}/edit")
    public String showEditResident(@PathVariable("apartmentId") Long apartmentId,
                                   @PathVariable("residentId") Long residentId,
                                   Model model) {
        Apartment apartment = apartmentRepository.findById(apartmentId)
                .orElseThrow(() -> new EntityNotFoundException("Apartment not found."));
        Resident resident = residentRepository.findById(residentId)
                .orElseThrow(() -> new EntityNotFoundException("Resident not found."));
        if (resident.getApartment() == null || !resident.getApartment().getId().equals(apartmentId)) {
            throw new IllegalStateException("Resident does not belong to this apartment.");
        }
        ResidentForm form = new ResidentForm();
        form.setName(resident.getName());
        form.setAge(resident.getAge());
        form.setUsesElevator(resident.isUsesElevator());
        model.addAttribute("apartment", apartment);
        model.addAttribute("residentForm", form);
        model.addAttribute("residentId", residentId);
        return "edit-resident";
    }

    @PostMapping("/apartments/{apartmentId}/residents/{residentId}/edit")
    public String editResident(@PathVariable("apartmentId") Long apartmentId,
                               @PathVariable("residentId") Long residentId,
                               @ModelAttribute("residentForm") ResidentForm form,
                               RedirectAttributes redirectAttributes,
                               Model model) {
        try {
            Apartment apartment = apartmentRepository.findById(apartmentId)
                    .orElseThrow(() -> new EntityNotFoundException("Apartment not found."));
            Resident resident = residentRepository.findById(residentId)
                    .orElseThrow(() -> new EntityNotFoundException("Resident not found."));
            if (resident.getApartment() == null || !resident.getApartment().getId().equals(apartmentId)) {
                throw new IllegalStateException("Resident does not belong to this apartment.");
            }
            resident.setName(form.getName());
            resident.setAge(form.getAge());
            resident.setUsesElevator(form.isUsesElevator());
            residentRepository.save(resident);
            redirectAttributes.addFlashAttribute("success", "Resident updated.");
            return "redirect:/apartments/" + apartmentId;
        } catch (RuntimeException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("apartment", apartmentRepository.findById(apartmentId)
                    .orElseThrow(() -> new EntityNotFoundException("Apartment not found.")));
            model.addAttribute("residentId", residentId);
            return "edit-resident";
        }
    }

    @PostMapping("/apartments/{apartmentId}/residents/{residentId}/delete")
    public String deleteResident(@PathVariable("apartmentId") Long apartmentId,
                                 @PathVariable("residentId") Long residentId,
                                 RedirectAttributes redirectAttributes) {
        try {
            Resident resident = residentRepository.findById(residentId)
                    .orElseThrow(() -> new EntityNotFoundException("Resident not found."));
            if (resident.getApartment() == null || !resident.getApartment().getId().equals(apartmentId)) {
                throw new IllegalStateException("Resident does not belong to this apartment.");
            }
            if (resident instanceof Owner) {
                Apartment apartment = resident.getApartment();
                List<Resident> residents = residentRepository.findByApartmentId(apartmentId);
                for (Resident other : residents) {
                    if (other instanceof Owner) {
                        continue;
                    }
                    residentRepository.delete(other);
                }
                resident.setApartment(null);
                residentRepository.save(resident);
                Long buildingId = apartment.getBuilding() == null ? null : apartment.getBuilding().getId();
                apartmentRepository.delete(apartment);
                residentRepository.delete(resident);
                redirectAttributes.addFlashAttribute("success", "Owner deleted along with the apartment.");
                return buildingId == null ? "redirect:/buildings" : "redirect:/buildings/" + buildingId;
            }
            residentRepository.delete(resident);
            redirectAttributes.addFlashAttribute("success", "Resident deleted.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/apartments/" + apartmentId;
    }

    public static class ApartmentForm {
        private int apartmentNumber;
        private int floor;
        private double area;
        private boolean hasPet;
        private String ownerName;
        private int ownerAge;
        private boolean ownerUsesElevator;
        private List<ResidentForm> residents = new ArrayList<>();

        public int getApartmentNumber() {
            return apartmentNumber;
        }

        public void setApartmentNumber(int apartmentNumber) {
            this.apartmentNumber = apartmentNumber;
        }

        public int getFloor() {
            return floor;
        }

        public void setFloor(int floor) {
            this.floor = floor;
        }

        public double getArea() {
            return area;
        }

        public void setArea(double area) {
            this.area = area;
        }

        public boolean isHasPet() {
            return hasPet;
        }

        public void setHasPet(boolean hasPet) {
            this.hasPet = hasPet;
        }

        public String getOwnerName() {
            return ownerName;
        }

        public void setOwnerName(String ownerName) {
            this.ownerName = ownerName;
        }

        public int getOwnerAge() {
            return ownerAge;
        }

        public void setOwnerAge(int ownerAge) {
            this.ownerAge = ownerAge;
        }

        public boolean isOwnerUsesElevator() {
            return ownerUsesElevator;
        }

        public void setOwnerUsesElevator(boolean ownerUsesElevator) {
            this.ownerUsesElevator = ownerUsesElevator;
        }

        public List<ResidentForm> getResidents() {
            return residents;
        }

        public void setResidents(List<ResidentForm> residents) {
            this.residents = residents == null ? new ArrayList<>() : residents;
        }

        public void ensureResidentSlots(int count) {
            while (residents.size() < count) {
                residents.add(new ResidentForm());
            }
        }
    }

    public static class ResidentForm {
        private String name;
        private int age;
        private boolean usesElevator;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public int getAge() {
            return age;
        }

        public void setAge(int age) {
            this.age = age;
        }

        public boolean isUsesElevator() {
            return usesElevator;
        }

        public void setUsesElevator(boolean usesElevator) {
            this.usesElevator = usesElevator;
        }
    }

    public record ResidentRow(Long id, String name, int age, boolean usesElevator, boolean owner) {
    }
}

package com.example.domoupravitel.config;

import com.example.domoupravitel.model.Apartment;
import com.example.domoupravitel.model.Building;
import com.example.domoupravitel.model.Company;
import com.example.domoupravitel.model.Employee;
import com.example.domoupravitel.model.Owner;
import com.example.domoupravitel.model.Resident;
import com.example.domoupravitel.repository.ApartmentRepository;
import com.example.domoupravitel.repository.CompanyRepository;
import com.example.domoupravitel.repository.EmployeeRepository;
import com.example.domoupravitel.repository.OwnerRepository;
import com.example.domoupravitel.repository.ResidentRepository;
import com.example.domoupravitel.service.BuildingService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {
    private final CompanyRepository companyRepository;
    private final EmployeeRepository employeeRepository;
    private final BuildingService buildingService;
    private final ApartmentRepository apartmentRepository;
    private final OwnerRepository ownerRepository;
    private final ResidentRepository residentRepository;

    public DataInitializer(CompanyRepository companyRepository,
                           EmployeeRepository employeeRepository,
                           BuildingService buildingService,
                           ApartmentRepository apartmentRepository,
                           OwnerRepository ownerRepository,
                           ResidentRepository residentRepository) {
        this.companyRepository = companyRepository;
        this.employeeRepository = employeeRepository;
        this.buildingService = buildingService;
        this.apartmentRepository = apartmentRepository;
        this.ownerRepository = ownerRepository;
        this.residentRepository = residentRepository;
    }

    @Override
    public void run(String... args) {
        if (companyRepository.count() > 0) {
            return;
        }

        Company company = new Company();
        company.setName("Domoupravitel Demo");
        company.setAddress("1 Demo Street");
        company = companyRepository.save(company);

        Employee employeeOne = new Employee();
        employeeOne.setName("Ivan Petrov");
        employeeOne.setCompany(company);

        Employee employeeTwo = new Employee();
        employeeTwo.setName("Maria Dimitrova");
        employeeTwo.setCompany(company);

        employeeRepository.saveAll(List.of(employeeOne, employeeTwo));

        Building buildingOne = buildingService.addBuilding(buildSample("1 Vitosha Blvd", company));
        buildingService.addBuilding(buildSample("2 Vitosha Blvd", company));
        buildingService.addBuilding(buildSample("3 Vitosha Blvd", company));

        addSampleApartments(buildingOne);
    }

    private Building buildSample(String address, Company company) {
        Building building = new Building();
        building.setAddress(address);
        building.setNumberOfFloors(5);
        building.setTotalArea(800.0);
        building.setCommonPartsArea(120.0);
        building.setMaintenanceFeePerSqM(0.50);
        building.setRepairFundPerSqM(0.20);
        building.setElevatorFeePerPerson(2.00);
        building.setCompany(company);
        return building;
    }

    private void addSampleApartments(Building building) {
        if (building == null) {
            return;
        }

        addApartmentWithResidents(
                building,
                1,
                1,
                68.5,
                true,
                1,
                "Georgi Ivanov",
                42,
                true,
                List.of(
                        new ResidentSeed("Elena Ivanova", 40, true),
                        new ResidentSeed("Nikolay Ivanov", 12, true),
                        new ResidentSeed("Mila Ivanova", 6, false)
                )
        );

        addApartmentWithResidents(
                building,
                5,
                2,
                54.0,
                false,
                0,
                "Petya Stoyanova",
                34,
                true,
                List.of(
                        new ResidentSeed("Radoslav Stoyanov", 8, true),
                        new ResidentSeed("Boris Stoyanov", 4, false)
                )
        );

        addApartmentWithResidents(
                building,
                12,
                4,
                92.3,
                true,
                1,
                "Todor Hristov",
                58,
                false,
                List.of(
                        new ResidentSeed("Vanya Hristova", 55, true),
                        new ResidentSeed("Kalin Hristov", 25, true),
                        new ResidentSeed("Iva Hristova", 9, true)
                )
        );
    }

    private void addApartmentWithResidents(Building building,
                                           int apartmentNumber,
                                           int floor,
                                           double area,
                                           boolean hasPet,
                                           int petsUsingCommonAreas,
                                           String ownerName,
                                           int ownerAge,
                                           boolean ownerUsesElevator,
                                           List<ResidentSeed> residents) {
        Owner owner = new Owner();
        owner.setName(ownerName);
        owner.setAge(ownerAge);
        owner.setUsesElevator(ownerUsesElevator);
        owner = ownerRepository.save(owner);

        Apartment apartment = new Apartment();
        apartment.setApartmentNumber(apartmentNumber);
        apartment.setFloor(floor);
        apartment.setArea(area);
        apartment.setHasPet(hasPet);
        apartment.setPetsUsingCommonAreas(petsUsingCommonAreas);
        apartment.setPaid(false);
        apartment.setBuilding(building);
        apartment.setOwner(owner);
        apartment = apartmentRepository.save(apartment);

        owner.setApartment(apartment);
        ownerRepository.save(owner);

        if (residents == null) {
            return;
        }
        for (ResidentSeed residentSeed : residents) {
            if (residentSeed == null) {
                continue;
            }
            Resident resident = new Resident();
            resident.setName(residentSeed.name());
            resident.setAge(residentSeed.age());
            resident.setUsesElevator(residentSeed.usesElevator());
            resident.setApartment(apartment);
            residentRepository.save(resident);
        }
    }

    private record ResidentSeed(String name, int age, boolean usesElevator) {
    }
}

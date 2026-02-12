package com.example.domoupravitel.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Transient;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Building {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String address;

    @Min(1)
    private int numberOfFloors;

    @DecimalMin("0.0")
    private double totalArea;

    @DecimalMin("0.0")
    private double commonPartsArea;

    @DecimalMin("0.0")
    private double maintenanceFeePerSqM;

    @DecimalMin("0.0")
    private double repairFundPerSqM;

    @DecimalMin("0.0")
    private double elevatorFeePerPerson;

    @DecimalMin("0.0")
    private double petFee;

    @NotNull
    @ManyToOne(optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @NotNull
    @ManyToOne(optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @OneToMany(mappedBy = "building", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Apartment> apartments = new ArrayList<>();

    @Transient
    public double getTotalMonthlyFee() {
        return (totalArea * maintenanceFeePerSqM) + (commonPartsArea * repairFundPerSqM);
    }

    @Transient
    public int getApartmentCount() {
        return apartments == null ? 0 : apartments.size();
    }
}

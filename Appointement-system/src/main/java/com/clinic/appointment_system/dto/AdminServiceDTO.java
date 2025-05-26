package com.clinic.appointment_system.dto;

import com.clinic.appointment_system.model.Service;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class AdminServiceDTO {
    private Long id;
    private String name;
    private String description;
    private Double priceserviceFee; // Matches entity field name
    private boolean isAvailable;    // New field

     // Mapping constructor
    public AdminServiceDTO(Service service) {
        this.id = service.getId();
        this.name = service.getName();
        this.description = service.getDescription();
        this.priceserviceFee = service.getPriceserviceFee();
        this.isAvailable = service.isAvailable(); // Map the new field
    }
}
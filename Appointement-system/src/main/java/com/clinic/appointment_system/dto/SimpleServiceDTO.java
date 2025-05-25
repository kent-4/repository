package com.clinic.appointment_system.dto;

import com.clinic.appointment_system.model.Service;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class SimpleServiceDTO {
    private Long id;
    private String name;
    // Add other service fields if needed by the referral display

    public SimpleServiceDTO(Service service) {
        if (service != null) {
            this.id = service.getId();
            this.name = service.getName();
        }
    }
}

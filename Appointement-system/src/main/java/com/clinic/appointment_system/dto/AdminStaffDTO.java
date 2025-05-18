// Appointement-system/src/main/java/com/clinic/appointment_system/dto/AdminStaffDTO.java
package com.clinic.appointment_system.dto;

import com.clinic.appointment_system.model.Staff;
import com.clinic.appointment_system.model.User;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class AdminStaffDTO {
    private Long staffRecordId; // The ID from the Staff table
    private Long userId;
    private String firstName;
    private String lastName;
    private String email;
    private String role;
    private boolean enabled;
    // Add any other Staff-specific fields you want to display

    public AdminStaffDTO(Staff staff) {
        this.staffRecordId = staff.getStaffId();
        if (staff.getUserAccount() != null) {
            User user = staff.getUserAccount();
            this.userId = user.getId();
            this.firstName = user.getFirstName(); // Assuming User model holds these
            this.lastName = user.getLastName();
            this.email = user.getEmail();
            this.role = user.getRole();
            this.enabled = user.isEnabled();
        }
    }
}
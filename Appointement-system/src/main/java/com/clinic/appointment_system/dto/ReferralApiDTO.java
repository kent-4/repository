package com.clinic.appointment_system.dto;

import com.clinic.appointment_system.model.Referral;
import com.clinic.appointment_system.model.ReferralType;
import com.clinic.appointment_system.model.Service; // Ensure Service is imported
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Data
@NoArgsConstructor
public class ReferralApiDTO {
    private Long referralId;
    private LocalDateTime referralDate;
    private ReferralType referralType;
    private String reasonForReferral;
    private String clinicalSummaryForReferral; // Added for completeness if needed by JS

    private SimpleDoctorDTO referredToInternalDoctor;
    private List<SimpleServiceDTO> referredToServices; // Using SimpleServiceDTO

    // Add other fields from Referral that your JavaScript might need, e.g., status
    // For example:
    // private com.clinic.appointment_system.model.ReferralStatus status;


    public ReferralApiDTO(Referral referral) {
        if (referral == null) {
            return;
        }
        this.referralId = referral.getReferralId();
        this.referralDate = referral.getReferralDate();
        this.referralType = referral.getReferralType();
        this.reasonForReferral = referral.getReasonForReferral();
        this.clinicalSummaryForReferral = referral.getClinicalSummaryForReferral();
        // this.status = referral.getStatus();


        if (referral.getReferredToInternalDoctor() != null) {
            this.referredToInternalDoctor = new SimpleDoctorDTO(referral.getReferredToInternalDoctor());
        }

        if (referral.getReferredToServices() != null && !referral.getReferredToServices().isEmpty()) {
            this.referredToServices = referral.getReferredToServices().stream()
                                        .map(SimpleServiceDTO::new) // Assuming SimpleServiceDTO exists
                                        .collect(Collectors.toList());
        }
    }
}

// You would also need SimpleServiceDTO if it's not already defined:
// package com.clinic.appointment_system.dto;
// import com.clinic.appointment_system.model.Service;
// import lombok.Data;
// import lombok.NoArgsConstructor;
// @Data
// @NoArgsConstructor
// class SimpleServiceDTO {
//     private Long id;
//     private String name;
//     public SimpleServiceDTO(Service service) {
//         if (service != null) {
//             this.id = service.getId();
//             this.name = service.getName();
//         }
//     }
// }

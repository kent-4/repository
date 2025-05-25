package com.clinic.appointment_system.dto;

// import com.clinic.appointment_system.model.Referral; // No longer directly needed
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PatientReferralsResponseDTO {
    private List<ReferralApiDTO> pendingDoctorReferrals;   // Changed from List<Referral>
    private List<ReferralApiDTO> pendingServiceReferrals;  // Changed from List<Referral>
    private String patientFirstName;
    private String patientLastName;
}

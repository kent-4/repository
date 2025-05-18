package com.clinic.appointment_system.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.HashSet; // Import HashSet
import java.util.Set;    // Import Set

@Entity
@Data
@NoArgsConstructor
@Table(name = "staff")
public class Staff {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long staffId;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", referencedColumnName = "id", unique = true)
    private User userAccount;

    // Services this staff member is qualified to perform/manage
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "staff_qualified_services",
        joinColumns = @JoinColumn(name = "staff_id"),
        inverseJoinColumns = @JoinColumn(name = "service_id")
    )
    @ToString.Exclude // Avoid issues with Lombok's toString
    @EqualsAndHashCode.Exclude // Avoid issues with Lombok's equals/hashCode
    private Set<Service> qualifiedServices = new HashSet<>();

    // Helper methods to manage qualifiedServices
    public void addQualifiedService(Service service) {
        this.qualifiedServices.add(service);
        // service.getQualifiedStaff().add(this); // If bidirectional, uncomment and add getQualifiedStaff to Service
    }

    public void removeQualifiedService(Service service) {
        this.qualifiedServices.remove(service);
        // service.getQualifiedStaff().remove(this); // If bidirectional
    }
}
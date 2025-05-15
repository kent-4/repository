// Path: Appointement-system/src/main/java/com/clinic/appointment_system/dto/DoctorDisplaySlotDTO.java
package com.clinic.appointment_system.dto;

import java.time.LocalDateTime;

public class DoctorDisplaySlotDTO {
    private LocalDateTime startTimestamp;
    private LocalDateTime endTimestamp;
    private int remainingCapacity;

    public DoctorDisplaySlotDTO(LocalDateTime startTimestamp, LocalDateTime endTimestamp, int remainingCapacity) {
        this.startTimestamp = startTimestamp;
        this.endTimestamp = endTimestamp;
        this.remainingCapacity = remainingCapacity;
    }

    // Getters
    public LocalDateTime getStartTimestamp() {
        return startTimestamp;
    }

    public LocalDateTime getEndTimestamp() {
        return endTimestamp;
    }

    public int getRemainingCapacity() {
        return remainingCapacity;
    }

    // Optional Setters if needed, though constructor initialization is common for DTOs
    public void setStartTimestamp(LocalDateTime startTimestamp) {
        this.startTimestamp = startTimestamp;
    }

    public void setEndTimestamp(LocalDateTime endTimestamp) {
        this.endTimestamp = endTimestamp;
    }

    public void setRemainingCapacity(int remainingCapacity) {
        this.remainingCapacity = remainingCapacity;
    }
}
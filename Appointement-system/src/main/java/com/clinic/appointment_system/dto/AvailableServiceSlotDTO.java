// Path: Appointement-system/src/main/java/com/clinic/appointment_system/dto/AvailableServiceSlotDTO.java
package com.clinic.appointment_system.dto;

import java.time.LocalDateTime;

public class AvailableServiceSlotDTO {
    private LocalDateTime startTimestamp;
    private LocalDateTime endTimestamp;
    private int remainingCapacity; // Uncommented and will be used

    // Updated constructor
    public AvailableServiceSlotDTO(LocalDateTime startTimestamp, LocalDateTime endTimestamp, int remainingCapacity) {
        this.startTimestamp = startTimestamp;
        this.endTimestamp = endTimestamp;
        this.remainingCapacity = remainingCapacity;
    }

    // Getters
    public LocalDateTime getStartTimestamp() { return startTimestamp; }
    public void setStartTimestamp(LocalDateTime startTimestamp) { this.startTimestamp = startTimestamp; }
    public LocalDateTime getEndTimestamp() { return endTimestamp; }
    public void setEndTimestamp(LocalDateTime endTimestamp) { this.endTimestamp = endTimestamp; }
    public int getRemainingCapacity() { return remainingCapacity; } // Added getter
    public void setRemainingCapacity(int remainingCapacity) { this.remainingCapacity = remainingCapacity; } // Added setter
}
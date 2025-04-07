package com.clinic.appointment_system.dto;

import java.time.LocalDateTime;

public class AppointmentDTO {

    private Long id;
    private LocalDateTime startTimestamp;
    private LocalDateTime endTimestamp;

    public AppointmentDTO(Long id, LocalDateTime startTimestamp, LocalDateTime endTimestamp) {
        this.id = id;
        this.startTimestamp = startTimestamp;
        this.endTimestamp = endTimestamp;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getStartTimestamp() {
        return startTimestamp;
    }

    public void setStartTimestamp(LocalDateTime startTimestamp) {
        this.startTimestamp = startTimestamp;
    }

    public LocalDateTime getEndTimestamp() {
        return endTimestamp;
    }

    public void setEndTimestamp(LocalDateTime endTimestamp) {
        this.endTimestamp = endTimestamp;
    }
}
package com.clinic.appointment_system.dto;

import lombok.Data;

@Data
public class ServiceSlotDTO {
    private Long id;
    private String startTimestamp;
    private String endTimestamp;
	public void setStartTimestamp(String string) {
		// TODO Auto-generated method stub
		
	}
	public void setEndTimestamp(String string) {
		// TODO Auto-generated method stub
		
	}
}
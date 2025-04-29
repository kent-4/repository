document.addEventListener("DOMContentLoaded", function () {
    let doctorSelect = document.getElementById("doctor");
    let timeSlotSelect = document.getElementById("timeSlot");
    let startTimestampInput = document.getElementById("startTimestamp");
    let endTimestampInput = document.getElementById("endTimestamp");
    let appointmentDateInput = document.getElementById("appointmentDate");
    let emailInput = document.getElementById("email");

    doctorSelect.addEventListener("change", fetchAvailableSlots);
    appointmentDateInput.addEventListener("change", fetchAvailableSlots);
    
    document.getElementById("privacyAgreement").addEventListener("change", function() {
        document.getElementById("submitButton").disabled = !this.checked;
    });
	
	
	function fetchAvailableSlots() {
	        let doctorId = doctorSelect.value;
	        let selectedDate = appointmentDateInput.value;

	        if (!doctorId || !selectedDate) {
	            timeSlotSelect.innerHTML = '<option value="">Select a Time Slot</option>';
	            return;
	        }

	        const dateObj = new Date(selectedDate);
	        const formattedDate = dateObj.toISOString().split('T')[0];

	        fetch(`/api/doctors/${doctorId}/available-slots?date=${formattedDate}`)
	            .then(response => {
	                if (!response.ok) throw new Error("Failed to fetch slots");
	                return response.json();
	            })
	            .then(data => {
	                console.log("Available slots:", data);
	                timeSlotSelect.innerHTML = '<option value="">Select a Time Slot</option>';

	                if (data.length === 0) {
	                    timeSlotSelect.innerHTML = '<option value="">No available slots</option>';
	                    return;
	                }

	                data.forEach(slot => {
	                    let option = document.createElement("option");
	                    option.value = slot.id;
	                    
	                    const startFormatted = formatDateTime(slot.startTimestamp);
	                    const endFormatted = formatDateTime(slot.endTimestamp);
	                    option.textContent = startFormatted + ' - ' + endFormatted;

	                    option.dataset.startTimestamp = slot.startTimestamp;
	                    option.dataset.endTimestamp = slot.endTimestamp;
	                    option.dataset.startFormatted = startFormatted;
	                    option.dataset.endFormatted = endFormatted;

	                    // Disable if day off
	                    if (slot.dayOff) {
	                        option.disabled = true;
	                        option.textContent += " (Day Off)";
	                    }

	                    timeSlotSelect.appendChild(option);
	                });
	            })
	            .catch(error => {
	                console.error("Error fetching time slots:", error);
	                timeSlotSelect.innerHTML = '<option value="">No available slots</option>';
	            });
	    }

	    // Add date validation to prevent selecting past dates
	    appointmentDateInput.addEventListener("input", function() {
	        const selectedDate = new Date(this.value);
	        const today = new Date();
	        today.setHours(0, 0, 0, 0);
	        
	        if (selectedDate < today) {
	            this.value = '';
	            alert("You cannot select a date in the past.");
	        }
	    });

	// In the email blur event listener
	emailInput.addEventListener("blur", function() {
	    const email = this.value;
	    if (email) {
	        // Show loading indicator
	        document.getElementById("loadingIndicator").classList.remove("d-none");
	        
	        fetch(`/api/patients?email=${encodeURIComponent(email)}`)
	            .then(response => {
	                if (!response.ok) throw new Error("Failed to fetch patient");
	                return response.json();
	            })
	            .then(patient => {
	                if (patient) {
	                    document.getElementById("firstName").value = patient.firstName || '';
	                    document.getElementById("lastName").value = patient.lastName || '';
	                    document.getElementById("phoneNumber").value = patient.phoneNumber || '';
	                    
						// Replace the alert in the email blur listener with:
						const notification = document.getElementById("patientNotification");
						if (patient) {
						    notification.classList.remove("d-none");
						    setTimeout(() => notification.classList.add("d-none"), 5000);
						}
	                }
	            })
	            .catch(error => {
	                console.log("No existing patient found or error occurred");
	            })
	            .finally(() => {
	                document.getElementById("loadingIndicator").classList.add("d-none");
	            });
	    }
	});

    // Rest of your existing code...
    function formatDateTime(date) {
        const options = { 
            weekday: 'long',
            day: 'numeric', 
            month: 'long',
            year: 'numeric',
            hour: '2-digit', 
            minute: '2-digit',
            hour12: false
        };
        return new Date(date).toLocaleDateString('en-US', options);
    }

    function fetchAvailableSlots() {
        let doctorId = doctorSelect.value;
        let selectedDate = appointmentDateInput.value;

        if (!doctorId || !selectedDate) {
            timeSlotSelect.innerHTML = '<option value="">Select a Time Slot</option>';
            return;
        }

        const dateObj = new Date(selectedDate);
        const formattedDate = dateObj.toISOString().split('T')[0];

        fetch(`/api/doctors/${doctorId}/available-slots?date=${formattedDate}`)
            .then(response => {
                if (!response.ok) throw new Error("Failed to fetch slots");
                return response.json();
            })
            .then(data => {
                console.log("Available slots:", data);
                timeSlotSelect.innerHTML = '<option value="">Select a Time Slot</option>';

                if (data.length === 0) {
                    timeSlotSelect.innerHTML = '<option value="">No available slots</option>';
                    return;
                }

                data.forEach(slot => {
                    let option = document.createElement("option");
                    option.value = slot.id;
                    
                    const startFormatted = formatDateTime(slot.startTimestamp);
                    const endFormatted = formatDateTime(slot.endTimestamp);
                    option.textContent = startFormatted + ' - ' + endFormatted;

                    option.dataset.startTimestamp = slot.startTimestamp;
                    option.dataset.endTimestamp = slot.endTimestamp;
                    option.dataset.startFormatted = startFormatted;
                    option.dataset.endFormatted = endFormatted;

                    timeSlotSelect.appendChild(option);
                });
            })
            .catch(error => {
                console.error("Error fetching time slots:", error);
                timeSlotSelect.innerHTML = '<option value="">No available slots</option>';
            });
    }

    timeSlotSelect.addEventListener("change", function () {
        const selectedOption = timeSlotSelect.options[timeSlotSelect.selectedIndex];
        startTimestampInput.value = selectedOption.dataset.startTimestamp;
        endTimestampInput.value = selectedOption.dataset.endTimestamp;
        const startFormatted = selectedOption.dataset.startFormatted;
        const endFormatted = selectedOption.dataset.endFormatted;
        console.log("Start Timestamp:", startFormatted);
        console.log("End Timestamp:", endFormatted);
    });
});
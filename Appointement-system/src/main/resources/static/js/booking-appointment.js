document.addEventListener("DOMContentLoaded", function () {
    let doctorSelect = document.getElementById("doctor");
    let timeSlotSelect = document.getElementById("timeSlot");
    let startTimestampInput = document.getElementById("startTimestamp");
    let endTimestampInput = document.getElementById("endTimestamp");
    let appointmentDateInput = document.getElementById("appointmentDate");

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

        fetch(`/api/doctors/${doctorId}/available-slots?date=${selectedDate}`)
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
                    option.value = slot.id; // Or use a unique ID if needed
                    option.textContent = slot.startTimestamp + ' - ' + slot.endTimestamp; // Display time range

                    // Store timestamps as data attributes
                    option.dataset.startTimestamp = slot.startTimestamp;
                    option.dataset.endTimestamp = slot.endTimestamp;

                    timeSlotSelect.appendChild(option);
                });
            })
            .catch(error => {
                console.error("Error fetching time slots:", error);
                timeSlotSelect.innerHTML = '<option value="">No available slots</option>';
            });
    }

    timeSlotSelect.addEventListener("change", function () {
        // Get the selected option element
        const selectedOption = timeSlotSelect.options[timeSlotSelect.selectedIndex];

        // Access data attributes to get timestamps
        startTimestampInput.value = selectedOption.dataset.startTimestamp;
        endTimestampInput.value = selectedOption.dataset.endTimestamp;

        console.log("Start Timestamp:", startTimestampInput.value);
        console.log("End Timestamp:", endTimestampInput.value);
    });
});
document.getElementById("privacyAgreement").addEventListener("change", function () {
        document.getElementById("submitButton").disabled = !this.checked;
    });

document.addEventListener("DOMContentLoaded", function () {
    let serviceSelect = document.getElementById("service");
    let timeSlotSelect = document.getElementById("timeSlot");
    let startTimestampInput = document.getElementById("startTimestamp");
    let endTimestampInput = document.getElementById("endTimestamp");
    let appointmentDateInput = document.getElementById("appointmentDate");
	
	

    serviceSelect.addEventListener("change", fetchAvailableSlots);
    appointmentDateInput.addEventListener("change", fetchAvailableSlots);

    function fetchAvailableSlots() {
        let serviceId = serviceSelect.value;
        let selectedDate = appointmentDateInput.value;

        if (!serviceId || !selectedDate) {
            timeSlotSelect.innerHTML = '<option value="">Select a Time Slot</option>';
            return;
        }

        fetch(`/services/api/available-slots?serviceId=${serviceId}&date=${selectedDate}`)
            .then(response => {
                if (!response.ok) throw new Error("Failed to fetch slots");
                return response.json();
            })
            .then(data => {
                console.log("Available service slots:", data);
                timeSlotSelect.innerHTML = '<option value="">Select a Time Slot</option>';

                if (data.length === 0) {
                    timeSlotSelect.innerHTML = '<option value="">No available slots</option>';
                    return;
                }

                data.forEach(slot => {
                    let option = document.createElement("option");
                    option.value = slot.id;
                    option.textContent = slot.startTimestamp + ' - ' + slot.endTimestamp;

                    // Store timestamps as data attributes
                    option.dataset.startTimestamp = slot.startTimestamp;
                    option.dataset.endTimestamp = slot.endTimestamp;

                    timeSlotSelect.appendChild(option);
                });
            })
            .catch(error => {
                console.error("Error fetching service time slots:", error);
                timeSlotSelect.innerHTML = '<option value="">No available slots</option>';
            });
    }

    timeSlotSelect.addEventListener("change", function () {
        // Get the selected option element
        const selectedOption = timeSlotSelect.options[timeSlotSelect.selectedIndex];

        // Access data attributes to get timestamps
        startTimestampInput.value = selectedOption.dataset.startTimestamp;
        endTimestampInput.value = selectedOption.dataset.endTimestamp;

        console.log("Service Start Timestamp:", startTimestampInput.value);
        console.log("Service End Timestamp:", endTimestampInput.value);
    });
});
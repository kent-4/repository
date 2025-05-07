// Path: Appointement-system/src/main/resources/static/js/booking-appointment.js
document.addEventListener("DOMContentLoaded", function () {
    const doctorSelect = document.getElementById("doctor");
    const timeSlotSelect = document.getElementById("timeSlot");
    const startTimestampInput = document.getElementById("startTimestamp");
    // const endTimestampInput = document.getElementById("endTimestamp"); // End timestamp no longer needed for submission
    const appointmentDateInput = document.getElementById("appointmentDate");
    const emailInput = document.getElementById("email");
    const privacyCheckbox = document.getElementById("privacyAgreement");
    const submitButton = document.getElementById("submitButton");

    let flatpickrInstance = null;

    function initializeFlatpickr(disableDates = []) {
        if (flatpickrInstance) {
            flatpickrInstance.destroy();
        }
        const offDaysSet = new Set(Array.isArray(disableDates) ? disableDates : []);
        flatpickrInstance = flatpickr(appointmentDateInput, {
            altInput: true,
            altFormat: "F j, Y",
            dateFormat: "Y-m-d",
            minDate: "today",
            disable: disableDates,
            onDayCreate: function(dObj, dStr, fp, dayElem) {
                if (offDaysSet.has(dStr)) {
                    dayElem.classList.add("off-day");
                    dayElem.title = "Doctor is unavailable on this day";
                }
            },
            onChange: function(selectedDates, dateStr, instance) {
                console.log("Date selected:", dateStr);
                if (dateStr) {
                    fetchAvailableSlots();
                } else {
                    clearTimeSlots();
                }
                checkFormValidity();
            },
            onClose: function(selectedDates, dateStr, instance) {
                if (dateStr) {
                    instance.input.removeAttribute('required');
                } else {
                    instance.input.setAttribute('required', 'required');
                }
            }
        });
        if (!appointmentDateInput.value) {
            appointmentDateInput.setAttribute('required', 'required');
       }
    }

    function fetchDoctorOffDays(doctorId) {
        if (!doctorId) {
            initializeFlatpickr([]);
            return;
        }
        fetch(`/api/doctors/${doctorId}/off-days`)
            .then(response => {
                if (!response.ok) {
                    console.error("Failed to fetch off days, status:", response.status);
                    return response.text().then(text => { throw new Error(text || "Server error") });
                }
                const contentType = response.headers.get("content-type");
                if (contentType && contentType.includes("application/json")) {
                    return response.json();
                } else {
                    return response.text().then(text => {
                        console.warn("Received non-JSON response for off-days:", text);
                        return [];
                    });
                }
            })
            .then(offDays => {
                console.log("Doctor off days:", offDays);
                const validOffDays = Array.isArray(offDays) ? offDays : [];
                initializeFlatpickr(validOffDays);
            })
            .catch(error => {
                console.error("Error fetching doctor off days:", error);
                initializeFlatpickr([]);
            });
    }

    function fetchAvailableSlots() {
        let doctorId = doctorSelect.value;
        let selectedDate = appointmentDateInput.value; // YYYY-MM-DD

        console.log(`Workspaceing slots for doctor ${doctorId} on date ${selectedDate}`);
        clearTimeSlots();

        if (!doctorId || !selectedDate) {
            timeSlotSelect.innerHTML = '<option value="">Select Doctor and Date First</option>';
            timeSlotSelect.disabled = true;
            return;
        }

        timeSlotSelect.innerHTML = '<option value="">Loading...</option>'; // Indicate loading
        timeSlotSelect.disabled = true;

        fetch(`/api/doctors/${doctorId}/available-slots?date=${selectedDate}`)
            .then(response => {
                if (!response.ok) {
                    console.error("Failed to fetch slots, status:", response.status);
                    return response.text().then(text => {
                        throw new Error(`Failed to fetch slots: ${response.status} - ${text}`);
                    });
                }
                const contentType = response.headers.get("content-type");
                if (contentType && contentType.includes("application/json")) {
                    return response.json();
                } else {
                    console.warn("Received non-JSON response for available-slots, assuming no slots.");
                    return [];
                }
            })
            .then(data => {
                console.log("Available hourly slots received:", data);
                timeSlotSelect.disabled = false;
                timeSlotSelect.innerHTML = '<option value="">Select a Time Slot</option>';

                if (!Array.isArray(data)) {
                    console.error("Received non-array data for slots:", data);
                    timeSlotSelect.innerHTML = '<option value="">Error loading slots</option>';
                    return;
                }

                if (data.length === 0) {
                    timeSlotSelect.innerHTML = '<option value="">No available slots for this date</option>';
                    return;
                }

                data.forEach(slot => {
                    let option = document.createElement("option");
                    // The value of the option will be the *start timestamp* string
                    option.value = slot.startTimestamp;

                    const startFormatted = formatTime(slot.startTimestamp);
                    const endFormatted = formatTime(slot.endTimestamp);
                    option.textContent = `${startFormatted} - ${endFormatted}`; // Display e.g., "09:00 - 10:00"

                    // Store full timestamps just in case, though value is now startTimestamp
                    option.dataset.startTimestamp = slot.startTimestamp;
                    option.dataset.endTimestamp = slot.endTimestamp;

                    timeSlotSelect.appendChild(option);
                });
            })
            .catch(error => {
                console.error("Error fetching or processing time slots:", error);
                timeSlotSelect.disabled = false;
                timeSlotSelect.innerHTML = `<option value="">Error loading slots</option>`;
            });
    }

    function clearTimeSlots() {
        timeSlotSelect.innerHTML = '<option value="">Select Date First</option>';
        timeSlotSelect.disabled = true;
        startTimestampInput.value = '';
        // endTimestampInput.value = ''; // End timestamp input is removed/unused
    }

    function formatTime(dateTimeString) {
        try {
             const date = new Date(dateTimeString);
             const options = { hour: '2-digit', minute: '2-digit', hour12: true }; // Use hour12: true for AM/PM
            // Adjust locale for desired format, e.g., 'en-US'
             return date.toLocaleTimeString('en-US', options);
        } catch (e) {
            console.error("Error formatting time:", dateTimeString, e);
            return "Invalid Time";
        }
    }

    doctorSelect.addEventListener("change", function () {
        const doctorId = this.value;
        appointmentDateInput.value = ''; // Clear date
        if (flatpickrInstance) flatpickrInstance.clear(); // Clear flatpickr
        clearTimeSlots();
        fetchDoctorOffDays(doctorId);
        checkFormValidity(); // Recheck validity
    });

    timeSlotSelect.addEventListener("change", function () {
        const selectedOption = this.options[this.selectedIndex];
        if (selectedOption && selectedOption.value) {
            // The value of the option *is* the start timestamp string
            startTimestampInput.value = selectedOption.value;
            console.log("Start Timestamp Set:", startTimestampInput.value);
        } else {
            startTimestampInput.value = '';
        }
        checkFormValidity();
    });

    function checkFormValidity() {
        const isPrivacyChecked = privacyCheckbox.checked;
        // Check if a valid time slot (which has a value = start timestamp) is selected
        const isTimeSlotSelected = timeSlotSelect.value !== "";
        const isFormFilled = doctorSelect.value &&
                             appointmentDateInput.value &&
                             isTimeSlotSelected && // Use the new check
                             document.getElementById("firstName").value &&
                             document.getElementById("lastName").value &&
                             document.getElementById("phoneNumber").value &&
                             emailInput.value &&
                             document.getElementById("reason").value;

        submitButton.disabled = !(isPrivacyChecked && isFormFilled);
         // Debugging
        // console.log(`Validity Check: Privacy=${isPrivacyChecked}, Filled=${isFormFilled}, TimeSlot=${isTimeSlotSelected}, Button Disabled=${!(isPrivacyChecked && isFormFilled)}`);
    }

    privacyCheckbox.addEventListener("change", checkFormValidity);

    [doctorSelect, timeSlotSelect, document.getElementById("firstName"), document.getElementById("lastName"), document.getElementById("phoneNumber"), emailInput, document.getElementById("reason")].forEach(el => {
        el.addEventListener('input', checkFormValidity);
        el.addEventListener('change', checkFormValidity);
    });

    emailInput.addEventListener("blur", function() {
        const email = this.value;
        if (email) {
            document.getElementById("loadingIndicator").classList.remove("d-none");
            fetch(`/api/patients?email=${encodeURIComponent(email)}`)
                .then(response => {
                    if (!response.ok) {
                        // Don't throw error for 404 or similar, just means no patient found
                        console.log("Patient lookup response not OK:", response.status);
                        return null;
                    }
                    const contentType = response.headers.get("content-type");
                    if (contentType && contentType.includes("application/json")) {
                        return response.json();
                    } else {
                        console.log("Patient lookup returned non-JSON.");
                        return null;
                    }
                })
                .then(patient => {
                    if (patient && patient.patientId) { // Check if patient data is valid
                        document.getElementById("firstName").value = patient.firstName || '';
                        document.getElementById("lastName").value = patient.lastName || '';
                        document.getElementById("phoneNumber").value = patient.phoneNumber || '';
                        const notification = document.getElementById("patientNotification");
                        notification.classList.remove("d-none");
                        setTimeout(() => notification.classList.add("d-none"), 5000);
                        checkFormValidity();
                    } else {
                        console.log("No existing patient found for email:", email);
                        // Optional: Clear fields if you *only* want existing patients? Or leave as is for new patient entry.
                         // document.getElementById("firstName").value = '';
                         // document.getElementById("lastName").value = '';
                         // document.getElementById("phoneNumber").value = '';
                    }
                })
                .catch(error => {
                    console.error("Error during patient lookup:", error);
                })
                .finally(() => {
                    document.getElementById("loadingIndicator").classList.add("d-none");
                });
        }
    });

    // Initial Setup
    initializeFlatpickr([]);
    clearTimeSlots();
    checkFormValidity();

}); // End DOMContentLoaded
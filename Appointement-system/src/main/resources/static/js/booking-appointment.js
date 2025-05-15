// Refactored booking-appointment.js
document.addEventListener("DOMContentLoaded", function () {
    // --- DOM Element Selection ---
    const doctorSelect = document.getElementById("doctor");
    const timeSlotSelect = document.getElementById("timeSlot");
    const startTimestampInput = document.getElementById("startTimestamp");
    const appointmentDateFlatpickrInput = document.getElementById("appointmentDateFlatpickr");
    const appointmentDateActualInput = document.getElementById("appointmentDateActual");
    const emailInput = document.getElementById("email");
    const privacyCheckbox = document.getElementById("privacyAgreement");
    const submitButton = document.getElementById("submitButton");
    const submitButtonText = document.getElementById("submitButtonText");
    const submitButtonSpinner = document.getElementById("submitButtonSpinner");

    const firstNameInput = document.getElementById("firstName");
    const lastNameInput = document.getElementById("lastName");
    const phoneNumberInput = document.getElementById("phoneNumber");
    const reasonInput = document.getElementById("reason");
    const charCounter = document.getElementById("charCounter");

    const patientNotification = document.getElementById("patientNotification");
    const emailLoadingIndicatorWrapper = document.getElementById("emailLoadingIndicatorWrapper");
    const emailStaticIcon = document.getElementById("emailStaticIcon"); // Corrected ID
    const dateLoadingIndicatorWrapper = document.getElementById("dateLoadingIndicatorWrapper");
    const dateStaticIcon = document.getElementById("dateStaticIcon"); // Corrected ID
    const slotLoadingIndicatorWrapper = document.getElementById("slotLoadingIndicatorWrapper");
    const slotStaticIcon = document.getElementById("slotStaticIcon"); // Corrected ID

    const dateInfoText = document.getElementById("dateInfo");
    const slotInfoText = document.getElementById("slotInfo");
    const form = document.getElementById("bookAppointmentForm");
    const generalFormError = document.getElementById("generalFormError");

    const step1 = document.getElementById("step-1");
    const step2 = document.getElementById("step-2");
    const step3 = document.getElementById("step-3");

    let flatpickrInstance = null;
    let slotsDataCache = []; // Cache for slots data to avoid re-fetching if only time changes

    // --- Helper Functions ---
    function showLoading(indicatorWrapper, staticIconElement, infoTextElement, infoMessage) {
        indicatorWrapper?.classList.remove('d-none');
        staticIconElement?.classList.add('d-none');
        if (infoTextElement) {
            infoTextElement.textContent = infoMessage || 'Loading...';
            infoTextElement.classList.remove('d-none');
        }
    }

    function hideLoading(indicatorWrapper, staticIconElement, infoTextElement) {
        indicatorWrapper?.classList.add('d-none');
        staticIconElement?.classList.remove('d-none');
        infoTextElement?.classList.add('d-none');
    }

    function updateStepIndicator() {
        const doctorSelected = doctorSelect.value !== "";
        const dateSelected = appointmentDateActualInput.value !== "" && flatpickrInstance && flatpickrInstance.selectedDates.length > 0;
        const timeSlotSelected = timeSlotSelect.value !== "" && !timeSlotSelect.disabled;
        const reasonEntered = reasonInput.value.trim() !== ""; // Consider if reason marks step 3 active

        [step1, step2, step3].forEach(step => step?.classList.remove('active', 'completed'));

        step1?.classList.add('completed'); // Personal details always considered "started"

        if (doctorSelected) {
            step2?.classList.add('active');
            if (dateSelected) {
                 step2?.classList.add('completed');
                 if (timeSlotSelected) {
                    step3?.classList.add('active'); // Move to reason after slot selection
                 } else {
                    step3?.classList.remove('active','completed');
                 }
            } else {
                 step2?.classList.remove('completed');
                 step3?.classList.remove('active','completed');
            }
        } else {
            step1?.classList.add('active'); // If no doctor, only step 1 is active
            step2?.classList.remove('active', 'completed');
            step3?.classList.remove('active', 'completed');
        }
    }


    function showGeneralError(message) {
        if (generalFormError) {
            generalFormError.innerHTML = `<i class="bi bi-exclamation-triangle-fill me-2"></i> ${message}`;
            generalFormError.classList.remove('d-none');
            generalFormError.scrollIntoView({ behavior: 'smooth', block: 'center' });
        }
    }
    function clearGeneralError() {
        if (generalFormError) {
            generalFormError.classList.add('d-none');
            generalFormError.textContent = '';
        }
    }

    function initializeFlatpickr(disableDates = []) {
        if (flatpickrInstance) {
            flatpickrInstance.destroy();
        }
        const offDaysSet = new Set(Array.isArray(disableDates) ? disableDates : []);
        flatpickrInstance = flatpickr(appointmentDateFlatpickrInput, {
            altInput: false, // We are using a hidden input for the actual value
            dateFormat: "Y-m-d", // This will be the format of the actual hidden input
            minDate: "today",
            disable: disableDates,
            onDayCreate: function(dObj, dStr, fp, dayElem) {
                if (offDaysSet.has(dStr)) {
                    dayElem.classList.add("off-day");
                    dayElem.title = "Doctor is unavailable on this day.";
                }
            },
            onChange: function(selectedDates, dateStr, instance) {
                appointmentDateActualInput.value = dateStr; // Update the hidden input
                if (dateStr) {
                    fetchAvailableSlots(); // Fetch new slots for the selected date
                    appointmentDateFlatpickrInput.classList.remove('is-invalid');
                    appointmentDateFlatpickrInput.classList.add('is-valid');
                } else {
                    clearTimeSlots();
                    appointmentDateFlatpickrInput.classList.remove('is-valid');
                    appointmentDateActualInput.value = ""; // Clear hidden actual date too
                }
                checkFormValidity();
                updateStepIndicator();
            },
            onClose: function(selectedDates, dateStr, instance) {
                if (!dateStr && appointmentDateFlatpickrInput.hasAttribute('required')) {
                    appointmentDateFlatpickrInput.classList.add('is-invalid');
                }
                updateStepIndicator();
            }
        });
        appointmentDateFlatpickrInput.placeholder = doctorSelect.value ? "Select Date..." : "Select Doctor First...";
    }

    async function fetchDoctorOffDays(doctorId) {
        if (!doctorId) {
            initializeFlatpickr([]);
            appointmentDateFlatpickrInput.placeholder = "Select Doctor First...";
            appointmentDateActualInput.value = "";
            return;
        }
        showLoading(dateLoadingIndicatorWrapper, dateStaticIcon, dateInfoText, "Loading schedule...");
        try {
            const response = await fetch(`/api/doctors/${doctorId}/off-days`);
            if (!response.ok) {
                const errorText = await response.text().catch(() => `Status ${response.status}`);
                throw new Error(`Failed to fetch off-days: ${errorText}`);
            }
            const contentType = response.headers.get("content-type");
            let offDays = [];
            if (contentType && contentType.includes("application/json")) {
                offDays = await response.json();
            }
            initializeFlatpickr(Array.isArray(offDays) ? offDays : []);
        } catch (error) {
            console.error("Error fetching doctor off days:", error);
            showGeneralError("Could not load doctor's schedule. Please try another doctor or refresh.");
            initializeFlatpickr([]);
        } finally {
            hideLoading(dateLoadingIndicatorWrapper, dateStaticIcon, dateInfoText);
            appointmentDateFlatpickrInput.placeholder = doctorSelect.value ? "Select Date..." : "Select Doctor First...";
        }
    }

	async function fetchAvailableSlots() {
	        const doctorId = doctorSelect.value;
	        const selectedDate = appointmentDateActualInput.value;
	        clearTimeSlots();

	        if (!doctorId || !selectedDate) {
	            timeSlotSelect.innerHTML = '<option value="" disabled selected>Select Doctor & Date</option>';
	            slotsDataCache = []; 
	            return;
	        }

	        showLoading(slotLoadingIndicatorWrapper, slotStaticIcon, slotInfoText, "Finding slots...");
	        timeSlotSelect.innerHTML = '<option value="" disabled selected>Loading...</option>';
	        timeSlotSelect.disabled = true;

	        try {
	            const response = await fetch(`/api/doctors/${doctorId}/available-slots?date=${selectedDate}`);
	            if (!response.ok) {
	                const errorText = await response.text().catch(() => `Status ${response.status}`);
	                throw new Error(`Failed to fetch slots: ${errorText}`);
	            }
	            const contentType = response.headers.get("content-type");
	            slotsDataCache = []; 
	            if (contentType && contentType.includes("application/json")) {
	                slotsDataCache = await response.json(); // This will now be List<DoctorDisplaySlotDTO>
	            }

	            timeSlotSelect.innerHTML = '<option value="" disabled selected>Select a Time</option>';
	            if (slotsDataCache.length === 0) {
	                timeSlotSelect.innerHTML = '<option value="" disabled>No slots available</option>';
	            } else {
	                slotsDataCache.forEach(slot => {
	                    // slot directly has startTimestamp, endTimestamp, and remainingCapacity
	                    const option = document.createElement("option");
	                    option.value = slot.startTimestamp; 
	                    const startFormatted = formatTime(slot.startTimestamp);
	                    const endFormatted = formatTime(slot.endTimestamp);
	                    // Display remaining capacity
	                    option.textContent = `${startFormatted} - ${endFormatted} (${slot.remainingCapacity} slots available)`;
	                    timeSlotSelect.appendChild(option);
	                });
	            }
	        } catch (error) {
	            console.error("Error fetching time slots:", error);
	            slotsDataCache = [];
	            timeSlotSelect.innerHTML = '<option value="" disabled>Error loading slots</option>';
	            showGeneralError("Could not load time slots. Please try a different date/doctor.");
	        } finally {
	            timeSlotSelect.disabled = slotsDataCache.length === 0;
	            hideLoading(slotLoadingIndicatorWrapper, slotStaticIcon, slotInfoText);
	            checkFormValidity();
	            updateStepIndicator();
	        }
	    }


    async function fetchPatientDetails(email) {
        if (!email || !emailInput.checkValidity()) return;
        showLoading(emailLoadingIndicatorWrapper, emailStaticIcon);
        patientNotification?.classList.add("d-none");

        try {
            const response = await fetch(`/api/patients?email=${encodeURIComponent(email)}`);
            if (!response.ok && response.status !== 404) {
                const errorText = await response.text().catch(() => `Status ${response.status}`);
                throw new Error(`Patient lookup failed: ${errorText}`);
            }
            if (response.status === 404) {
                console.log("Patient not found by email.");
                return;
            }
            const contentType = response.headers.get("content-type");
            if (contentType && contentType.includes("application/json")) {
                const patient = await response.json();
                if (patient && patient.patientId) {
                    firstNameInput.value = patient.firstName || '';
                    lastNameInput.value = patient.lastName || '';
                    phoneNumberInput.value = patient.phoneNumber || '';
                    [firstNameInput, lastNameInput, phoneNumberInput].forEach(el => {
                        el.dispatchEvent(new Event('input', { bubbles: true })); // Trigger validation/feedback
                    });
                    patientNotification?.classList.remove("d-none");
                    setTimeout(() => patientNotification?.classList.add("d-none"), 7000);
                }
            }
        } catch (error) {
            console.error("Error during patient lookup:", error);
        } finally {
            hideLoading(emailLoadingIndicatorWrapper, emailStaticIcon);
            checkFormValidity();
        }
    }

    function clearTimeSlots() {
        timeSlotSelect.innerHTML = '<option value="" disabled selected>Select Date First</option>';
        timeSlotSelect.disabled = true;
        startTimestampInput.value = ''; // This is the crucial hidden input for submission
        timeSlotSelect.classList.remove('is-invalid', 'is-valid');
        slotsDataCache = []; // Clear cache
    }

    function formatTime(dateTimeString) {
        try {
            const date = new Date(dateTimeString);
            return date.toLocaleTimeString('en-US', { hour: '2-digit', minute: '2-digit', hour12: true });
        } catch (e) { return "Invalid Time"; }
    }

    function checkFormValidity() {
        const isPrivacyChecked = privacyCheckbox.checked;
        const formIsValid = form.checkValidity(); // Leverage Bootstrap's overall check
        submitButton.disabled = !(isPrivacyChecked && formIsValid);
    }

    // Event Listeners
    doctorSelect.addEventListener("change", function () {
        fetchDoctorOffDays(this.value);
        clearTimeSlots();
        appointmentDateFlatpickrInput.value = ''; // Clear visual date picker
        appointmentDateActualInput.value = ''; // Clear actual hidden date
        if (flatpickrInstance) flatpickrInstance.clear();

        this.classList.remove('is-invalid');
        this.value ? this.classList.add('is-valid') : this.classList.remove('is-valid');
        appointmentDateFlatpickrInput.classList.remove('is-valid', 'is-invalid'); // Reset date validation display
        checkFormValidity();
        updateStepIndicator();
    });

    timeSlotSelect.addEventListener("change", function () {
        startTimestampInput.value = this.value || ''; // Set the hidden input for submission
        this.classList.remove('is-invalid');
        this.value ? this.classList.add('is-valid') : this.classList.remove('is-valid');
        checkFormValidity();
        updateStepIndicator();
    });

    let emailDebounceTimer;
    emailInput.addEventListener('input', function() {
        clearTimeout(emailDebounceTimer);
        if (this.value.length > 3 && this.value.includes('@')) { // Basic check before debouncing
            emailDebounceTimer = setTimeout(() => {
                if (this.checkValidity()) { // Check validity before API call
                     fetchPatientDetails(this.value);
                }
            }, 750);
        }
         // Trigger Bootstrap validation styling on input
        this.checkValidity() ? this.classList.remove('is-invalid') : this.classList.add('is-invalid');
        if(this.value === "") this.classList.remove('is-invalid', 'is-valid'); // Clear state if empty
        checkFormValidity();
    });


    if (reasonInput && charCounter) {
        reasonInput.addEventListener('input', () => {
            const currentLength = reasonInput.value.length;
            charCounter.textContent = `${currentLength}/500`;
            if (currentLength > 500) {
                reasonInput.classList.add('is-invalid');
                 charCounter.classList.add('text-danger');
            } else {
                reasonInput.classList.remove('is-invalid');
                 charCounter.classList.remove('text-danger');
            }
            // Also trigger standard validation styling
            reasonInput.checkValidity() ? reasonInput.classList.remove('is-invalid') : reasonInput.classList.add('is-invalid');
            checkFormValidity();
            updateStepIndicator(); // Update step as reason is often the last part of a step
        });
    }

    Array.from(form.elements).forEach(element => {
        if (element.willValidate && element.type !== 'hidden' && element.id !== 'appointmentDateFlatpickr' && element.id !== 'email') { // Exclude flatpickr and email (handled separately)
            const eventType = (element.tagName === 'SELECT' || element.type === 'checkbox' || element.type === 'radio') ? 'change' : 'input';
            element.addEventListener(eventType, function() {
                if (this.checkValidity()) {
                    this.classList.remove('is-invalid');
                    this.classList.add('is-valid');
                } else {
                    this.classList.add('is-invalid');
                    this.classList.remove('is-valid');
                }
                checkFormValidity();
                if (['doctor', 'timeSlotSelect', 'reason'].includes(this.id)) { // timeSlotSelect is the ID of the dropdown
                    updateStepIndicator();
                }
            });
        }
    });
    privacyCheckbox.addEventListener('change', function() {
        checkFormValidity();
        // Optionally, update step if privacy is the final action of a step
        // updateStepIndicator();
    });


    form.addEventListener('submit', function (event) {
        clearGeneralError();
        if (!form.checkValidity() || !privacyCheckbox.checked) { // Also explicitly check privacy here
            event.preventDefault();
            event.stopPropagation();
            showGeneralError("Please correct the errors highlighted and ensure all required fields are filled, including the privacy agreement.");
            
            // Mark all invalid fields
            Array.from(form.elements).forEach(el => {
                if (el.willValidate && !el.checkValidity()) {
                    el.classList.add('is-invalid');
                }
            });
            if (!privacyCheckbox.checked) {
                privacyCheckbox.classList.add('is-invalid'); // Style checkbox itself if possible
            }

            const firstInvalid = form.querySelector(':invalid:not(fieldset)');
            firstInvalid?.focus();
        } else {
            submitButtonText.textContent = 'Booking...';
            submitButtonSpinner.classList.remove('d-none');
            submitButton.disabled = true;
        }
        form.classList.add('was-validated'); // Show Bootstrap validation styles on all fields
    }, false);

    // --- Initial Page Setup ---
    initializeFlatpickr([]);
    clearTimeSlots();
    checkFormValidity();
    updateStepIndicator();
    document.getElementById('currentYear').textContent = new Date().getFullYear(); // Set current year in footer
});
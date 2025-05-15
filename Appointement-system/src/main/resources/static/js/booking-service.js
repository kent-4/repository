// File: Appointement-system/src/main/resources/static/js/booking-service.js

document.addEventListener("DOMContentLoaded", function () {
    // --- DOM Element Selection ---
    const form = document.getElementById("bookServiceForm");
    const patientFirstNameInput = document.getElementById("patientFirstName");
    const patientLastNameInput = document.getElementById("patientLastName");
    const patientPhoneNumberInput = document.getElementById("patientPhoneNumber");
    const patientEmailInput = document.getElementById("patientEmail");

    const servicesCheckboxes = document.querySelectorAll('input[name="selectedServices"]');
    const serviceSelectionContainer = document.getElementById('servicesSelection'); // Container for styling
    const serviceSelectionError = document.getElementById("serviceSelectionError");

    // Date and Time Slot Elements
    const serviceBookingDateFlatpickrInput = document.getElementById("serviceBookingDateFlatpickr");
    // const serviceBookingDateActualInput = document.getElementById("serviceBookingDateActual"); // We'll get date from flatpickr input directly
    const serviceTimeSlotSelect = document.getElementById("serviceTimeSlot");

    const serviceDateStaticIcon = document.getElementById("serviceDateStaticIcon");
    const serviceDateLoadingIndicatorWrapper = document.getElementById("serviceDateLoadingIndicatorWrapper");
    const serviceDateInfo = document.getElementById("serviceDateInfo");
    const serviceDateInvalidFeedback = document.getElementById("serviceDateInvalidFeedback");


    const serviceTimeSlotStaticIcon = document.getElementById("serviceTimeSlotStaticIcon");
    const serviceTimeSlotLoadingIndicatorWrapper = document.getElementById("serviceTimeSlotLoadingIndicatorWrapper");
    const serviceTimeSlotInfo = document.getElementById("serviceTimeSlotInfo");
    const serviceTimeSlotInvalidFeedback = document.getElementById("serviceTimeSlotInvalidFeedback");


    const privacyCheckbox = document.getElementById("privacyAgreementService");
    const privacyAgreementSection = privacyCheckbox ? privacyCheckbox.closest('.agreement-section') : null;

    const submitButton = document.getElementById("submitServiceButton");
    const submitButtonText = document.getElementById("submitServiceButtonText");
    const submitButtonSpinner = document.getElementById("submitServiceButtonSpinner");
    const generalFormError = document.getElementById("generalFormErrorService");

    // Autofill related
    const servicePatientNotification = document.getElementById("servicePatientNotification");
    const serviceEmailLoadingIndicatorWrapper = document.getElementById("serviceEmailLoadingIndicatorWrapper");
    const serviceEmailStaticIcon = document.getElementById("serviceEmailStaticIcon");

    // Step indicator elements (optional, if you implement them)
    const stepSv1 = document.getElementById("step-sv-1");
    const stepSv2 = document.getElementById("step-sv-2");
    const stepSv3 = document.getElementById("step-sv-3");

    let serviceFlatpickrInstance = null;
    let emailDebounceTimer;

    // --- Helper Functions ---
    function showLoading(indicatorWrapper, staticIconElement, infoTextElement, infoMessage) {
        indicatorWrapper?.classList.remove('d-none');
        staticIconElement?.classList.add('d-none');
        if (infoTextElement) {
            infoTextElement.textContent = infoMessage || 'Loading...';
            infoTextElement.classList.remove('d-none', 'text-danger', 'text-success');
            infoTextElement.classList.add('text-muted');
        }
    }

    function hideLoading(indicatorWrapper, staticIconElement, infoTextElement, isError = false, successMessage = '') {
        indicatorWrapper?.classList.add('d-none');
        staticIconElement?.classList.remove('d-none');
        if (infoTextElement) {
            if (isError && !infoTextElement.textContent.includes("No slots")) { // Don't hide "No slots" message
                 infoTextElement.classList.add('d-none');
            } else if (successMessage) {
                infoTextElement.textContent = successMessage;
                infoTextElement.classList.remove('d-none', 'text-danger', 'text-muted');
                infoTextElement.classList.add('text-success');
            } else if (!infoTextElement.textContent.includes("No slots") && !infoTextElement.textContent.includes("Error")) {
                infoTextElement.classList.add('d-none');
            }
        }
    }

    function updateStepIndicator() {
        if (!stepSv1 || !stepSv2 || !stepSv3) return; // Exit if steps not defined

        const patientDetailsFilled = patientFirstNameInput.checkValidity() &&
                                   patientLastNameInput.checkValidity() &&
                                   patientPhoneNumberInput.checkValidity() &&
                                   patientEmailInput.checkValidity();
        const servicesSelected = Array.from(servicesCheckboxes).some(cb => cb.checked);
        const dateSelected = serviceBookingDateFlatpickrInput.value !== "" && serviceFlatpickrInstance && serviceFlatpickrInstance.selectedDates.length > 0;
        const timeSlotSelected = serviceTimeSlotSelect.value !== "" && !serviceTimeSlotSelect.disabled;


        [stepSv1, stepSv2, stepSv3].forEach(step => step.classList.remove('active', 'completed'));

        stepSv1.classList.add('active'); // Start with step 1 active
        if (patientDetailsFilled) {
            stepSv1.classList.add('completed');
            stepSv2.classList.add('active');
            if (servicesSelected) {
                stepSv2.classList.add('completed');
                stepSv3.classList.add('active');
                // Step 3 (Date & Time) remains active until both date and time are selected
                if (dateSelected && timeSlotSelected) {
                    stepSv3.classList.add('completed');
                }
            }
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

    function formatTime(dateTimeString) {
        try {
            const date = new Date(dateTimeString);
            return date.toLocaleTimeString('en-US', { hour: 'numeric', minute: '2-digit', hour12: true });
        } catch (e) {
            console.error("Time formatting error for service slots:", e);
            return "Invalid Time";
        }
    }

    // --- Service Date Picker and Slot Logic ---
    function initializeServiceDatePicker() {
        if (serviceFlatpickrInstance) {
            serviceFlatpickrInstance.destroy();
        }
        serviceFlatpickrInstance = flatpickr(serviceBookingDateFlatpickrInput, {
            dateFormat: "Y-m-d",
            minDate: "today",
            // disable: [], // Future: Could fetch clinic non-working days (e.g., Sundays if always closed)
            onChange: function(selectedDates, dateStr, instance) {
                if (dateStr) {
                    fetchAvailableServiceSlots(dateStr);
                    serviceBookingDateFlatpickrInput.classList.remove('is-invalid');
                    serviceBookingDateFlatpickrInput.classList.add('is-valid');
                    serviceDateInvalidFeedback.style.display = 'none';
                } else {
                    clearServiceTimeSlots();
                    serviceBookingDateFlatpickrInput.classList.remove('is-valid', 'is-invalid');
                }
                checkFormValidity();
                updateStepIndicator();
            },
            onClose: function(selectedDates, dateStr, instance) {
                if (!dateStr && serviceBookingDateFlatpickrInput.hasAttribute('required')) {
                    serviceBookingDateFlatpickrInput.classList.add('is-invalid');
                    serviceDateInvalidFeedback.style.display = 'block';
                }
                updateStepIndicator();
            }
        });
        serviceBookingDateFlatpickrInput.placeholder = "Select Date...";
    }

	async function fetchAvailableServiceSlots(selectedDate) {
	        clearServiceTimeSlots(true); 
	        if (!selectedDate) {
	            serviceTimeSlotSelect.innerHTML = '<option value="" disabled selected>Select Date First</option>';
	            hideLoading(serviceTimeSlotLoadingIndicatorWrapper, serviceTimeSlotStaticIcon, serviceTimeSlotInfo);
	            return;
	        }

	        showLoading(serviceTimeSlotLoadingIndicatorWrapper, serviceTimeSlotStaticIcon, serviceTimeSlotInfo, "Finding slots...");
	        serviceTimeSlotSelect.innerHTML = '<option value="" disabled selected>Loading...</option>';
	        serviceTimeSlotSelect.disabled = true;

	        try {
	            const response = await fetch(`/api/services/available-slots?date=${selectedDate}`);
	            if (!response.ok) {
	                const errorData = await response.json().catch(() => ({ message: `Server error: ${response.status}` }));
	                throw new Error(errorData.message || `Failed to fetch service slots`);
	            }
	            const slots = await response.json();

	            serviceTimeSlotSelect.innerHTML = '<option value="" disabled selected>Select a Time</option>';
	            if (slots.length === 0) {
	                serviceTimeSlotSelect.innerHTML = '<option value="" disabled>No service slots available</option>';
	                serviceTimeSlotInfo.textContent = "No service slots available for this date.";
	                serviceTimeSlotInfo.classList.remove('d-none', 'text-success');
	                serviceTimeSlotInfo.classList.add('text-muted');
	            } else {
	                slots.forEach(slot => {
	                    const option = document.createElement("option");
	                    option.value = slot.startTimestamp;
	                    const startFormatted = formatTime(slot.startTimestamp);
	                    const endFormatted = formatTime(slot.endTimestamp);
	                    // Display remaining capacity
	                    option.textContent = `${startFormatted} - ${endFormatted} (${slot.remainingCapacity} slots available)`;
	                    serviceTimeSlotSelect.appendChild(option);
	                });
	                hideLoading(serviceTimeSlotLoadingIndicatorWrapper, serviceTimeSlotStaticIcon, serviceTimeSlotInfo, false, "Slots loaded.");
	            }
	        } catch (error) {
	            console.error("Error fetching service time slots:", error);
	            serviceTimeSlotSelect.innerHTML = '<option value="" disabled>Error loading slots</option>';
	            serviceTimeSlotInfo.textContent = error.message || "Could not load slots.";
	            serviceTimeSlotInfo.classList.remove('d-none', 'text-success');
	            serviceTimeSlotInfo.classList.add('text-danger');
	            hideLoading(serviceTimeSlotLoadingIndicatorWrapper, serviceTimeSlotStaticIcon, null, true); 
	        } finally {
	            serviceTimeSlotSelect.disabled = serviceTimeSlotSelect.options.length <= 1;
	            checkFormValidity();
	            updateStepIndicator();
	        }
	    }

    function clearServiceTimeSlots(keepLoadingMessage = false) {
        serviceTimeSlotSelect.innerHTML = '<option value="" disabled selected>Select Date First</option>';
        serviceTimeSlotSelect.disabled = true;
        serviceTimeSlotSelect.classList.remove('is-invalid', 'is-valid');
        if (!keepLoadingMessage) {
             hideLoading(serviceTimeSlotLoadingIndicatorWrapper, serviceTimeSlotStaticIcon, serviceTimeSlotInfo);
        }
        checkFormValidity();
    }

    // --- Patient Details Auto-fill Logic ---
    async function fetchPatientServiceDetails(email) {
        if (!email || !patientEmailInput.checkValidity()) {
            hideLoading(serviceEmailLoadingIndicatorWrapper, serviceEmailStaticIcon);
            return;
        }
        showLoading(serviceEmailLoadingIndicatorWrapper, serviceEmailStaticIcon);
        servicePatientNotification?.classList.add("d-none");

        try {
            const response = await fetch(`/api/patients?email=${encodeURIComponent(email)}`);
            if (!response.ok && response.status !== 404) {
                const errorText = await response.text().catch(() => `Status ${response.status}`);
                console.error(`Patient lookup failed: ${errorText}`);
                return;
            }
            if (response.status === 404) {
                console.log("Patient not found by email for service booking.");
                // Optionally clear fields if user was editing an auto-filled record
                // patientFirstNameInput.value = ''; patientLastNameInput.value = ''; patientPhoneNumberInput.value = '';
                // [patientFirstNameInput, patientLastNameInput, patientPhoneNumberInput].forEach(el => el.classList.remove('is-valid', 'is-invalid'));
                return;
            }

            const patient = await response.json();
            if (patient && patient.patientId) {
                patientFirstNameInput.value = patient.firstName || '';
                patientLastNameInput.value = patient.lastName || '';
                patientPhoneNumberInput.value = patient.phoneNumber || '';

                [patientFirstNameInput, patientLastNameInput, patientPhoneNumberInput].forEach(el => {
                    el.dispatchEvent(new Event('input', { bubbles: true })); // Trigger validation styling
                    if (el.value && el.checkValidity()) el.classList.add('is-valid'); else el.classList.remove('is-valid');
                });
                servicePatientNotification?.classList.remove("d-none");
                setTimeout(() => servicePatientNotification?.classList.add("d-none"), 5000);
            }
        } catch (error) {
            console.error("Error during patient lookup for service booking:", error);
        } finally {
            hideLoading(serviceEmailLoadingIndicatorWrapper, serviceEmailStaticIcon);
            checkFormValidity();
            updateStepIndicator();
        }
    }

    // --- Validation and Form State ---
    function validateServiceSelection() {
        const isAnyServiceSelected = Array.from(servicesCheckboxes).some(checkbox => checkbox.checked);
        if (isAnyServiceSelected) {
            serviceSelectionError.style.display = 'none';
            serviceSelectionContainer?.classList.remove('is-invalid-section'); // Custom class for section border
        } else {
            serviceSelectionError.style.display = 'block';
            serviceSelectionContainer?.classList.add('is-invalid-section');
        }
        return isAnyServiceSelected;
    }

    function checkFormValidity() {
        const isPrivacyAgreed = privacyCheckbox ? privacyCheckbox.checked : true;
        const servicesSelected = validateServiceSelection();

        // Check validity of all required textual/email/tel inputs
        const patientInfoValid = [patientFirstNameInput, patientLastNameInput, patientPhoneNumberInput, patientEmailInput]
            .every(input => input.checkValidity());

        // Check validity of date and time (must have a selection)
        const dateSelected = serviceBookingDateFlatpickrInput.value !== "" && serviceFlatpickrInstance?.selectedDates.length > 0;
        const timeSlotSelected = serviceTimeSlotSelect.value !== "" && !serviceTimeSlotSelect.disabled;

        submitButton.disabled = !(isPrivacyAgreed && servicesSelected && patientInfoValid && dateSelected && timeSlotSelected);
    }


    // --- Event Listeners ---
    patientEmailInput?.addEventListener('input', function() {
        clearTimeout(emailDebounceTimer);
        const emailValue = this.value.trim();
        if (this.willValidate) { // Live validation styling
            this.checkValidity() ? this.classList.remove('is-invalid') : this.classList.add('is-invalid');
            if (this.value === "") this.classList.remove('is-invalid', 'is-valid');
            else if(this.checkValidity()) this.classList.add('is-valid');
        }
        if (emailValue.length > 3 && emailValue.includes('@') && this.checkValidity()) {
            emailDebounceTimer = setTimeout(() => {
                fetchPatientServiceDetails(emailValue);
            }, 750);
        }
        checkFormValidity();
        updateStepIndicator();
    });

    [patientFirstNameInput, patientLastNameInput, patientPhoneNumberInput].forEach(input => {
        input?.addEventListener('input', function() {
            if (this.willValidate) {
                this.checkValidity() ? this.classList.remove('is-invalid') : this.classList.add('is-invalid');
                 if (this.value === "" && !this.required) this.classList.remove('is-invalid', 'is-valid');
                 else if(this.checkValidity() && this.required && this.value !== "") this.classList.add('is-valid');

            }
            checkFormValidity();
            updateStepIndicator();
        });
    });

    servicesCheckboxes.forEach(checkbox => {
        checkbox.addEventListener('change', () => {
            validateServiceSelection();
            checkFormValidity();
            updateStepIndicator();
        });
    });

    if (serviceBookingDateFlatpickrInput) {
        initializeServiceDatePicker(); // Initialize date picker
    }

    serviceTimeSlotSelect?.addEventListener("change", function () {
        this.classList.remove('is-invalid');
        if (this.value) {
            this.classList.add('is-valid');
            serviceTimeSlotInvalidFeedback.style.display = 'none';
        } else {
            this.classList.remove('is-valid');
             // Don't add is-invalid here, let form submission handle it or onClose of datepicker
        }
        checkFormValidity();
        updateStepIndicator();
    });

    privacyCheckbox?.addEventListener('change', () => {
        if (privacyCheckbox.checked) {
            privacyCheckbox.classList.remove('is-invalid');
            privacyAgreementSection?.classList.remove('border-danger');
            const feedback = privacyCheckbox.closest('.form-check').querySelector('.invalid-feedback');
            if(feedback) feedback.style.display = 'none';
        }
        checkFormValidity();
        updateStepIndicator();
    });

    form?.addEventListener('submit', function (event) {
        clearGeneralError();
        const areServicesSelected = validateServiceSelection();
        let allFieldsValid = form.checkValidity(); // Bootstrap's overall check

        // Explicitly check custom controls like Flatpickr and dynamic select
        if (serviceBookingDateFlatpickrInput.value === "") {
            serviceBookingDateFlatpickrInput.classList.add('is-invalid');
            serviceDateInvalidFeedback.style.display = 'block';
            allFieldsValid = false;
        }
        if (serviceTimeSlotSelect.value === "" || serviceTimeSlotSelect.disabled) {
            serviceTimeSlotSelect.classList.add('is-invalid');
            serviceTimeSlotInvalidFeedback.style.display = 'block';
            allFieldsValid = false;
        }
        if (!privacyCheckbox.checked) {
            privacyCheckbox.classList.add('is-invalid'); // Ensure checkbox itself can show invalid state
            privacyAgreementSection?.classList.add('border-danger', 'is-invalid'); // Style the container
             const feedback = privacyCheckbox.closest('.form-check').querySelector('.invalid-feedback');
            if(feedback) feedback.style.display = 'block';
            allFieldsValid = false;
        }


        if (!allFieldsValid || !areServicesSelected) {
            event.preventDefault();
            event.stopPropagation();
            showGeneralError("Please correct the errors highlighted below and ensure all required fields are filled.");

            // Mark all Bootstrap-validated fields
            Array.from(form.elements).forEach(el => {
                if (el.willValidate && !el.checkValidity()) {
                    el.classList.add('is-invalid');
                }
            });

            const firstInvalid = form.querySelector('.is-invalid, .is-invalid-section');
            firstInvalid?.scrollIntoView({ behavior: 'smooth', block: 'center' });
            firstInvalid?.focus();
        } else {
            submitButtonText.textContent = 'Requesting Booking...';
            submitButtonSpinner.classList.remove('d-none');
            submitButton.disabled = true;
            // Form will submit
        }
        form.classList.add('was-validated'); // Show Bootstrap's feedback styles
    }, false);

    // --- Initial Page Setup ---
    clearServiceTimeSlots();
    checkFormValidity();
    updateStepIndicator();
    document.getElementById('currentYearService').textContent = new Date().getFullYear();
});
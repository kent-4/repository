// File: booking-appointment.js (Version 2 - Loop Fix)
// Handles the logic for the doctor appointment booking page, including referral fulfillment.

document.addEventListener("DOMContentLoaded", function () {
    // --- DOM Element Selection ---
    const form = document.getElementById("bookAppointmentForm");
    if (!form) {
        console.error("Booking form with ID 'bookAppointmentForm' not found. Script will not run.");
        return;
    }

    // Patient Detail Inputs
    const firstNameInput = document.getElementById("firstName");
    const lastNameInput = document.getElementById("lastName");
    const dateOfBirthInput = document.getElementById("dateOfBirth");
    const phoneNumberInput = document.getElementById("phoneNumber");
    const emailInput = document.getElementById("email");

    // Appointment Detail Inputs
    const doctorSelect = document.getElementById("doctor");
    const appointmentDateFlatpickrInput = document.getElementById("appointmentDateFlatpickr");
    const appointmentDateActualInput = document.getElementById("appointmentDateActual");
    const timeSlotSelect = document.getElementById("timeSlot");
    const startTimestampInput = document.getElementById("startTimestamp");
    const reasonInput = document.getElementById("reason");
    const charCounter = document.getElementById("charCounter");

    // Referral Elements
    const fulfillingReferralSelect = document.getElementById('fulfillingReferralId');
    const dynamicPendingDoctorReferralsSection = document.getElementById('dynamic-pending-doctor-referrals-section');
    const noDoctorReferralsMessage = document.getElementById('no-doctor-referrals-message');

    // UI Feedback Elements
    const patientNotification = document.getElementById("patientNotification");
    const emailLoadingIndicatorWrapper = document.getElementById("emailLoadingIndicatorWrapper");
    const emailStaticIcon = document.getElementById("emailStaticIcon");
    const dateLoadingIndicatorWrapper = document.getElementById("dateLoadingIndicatorWrapper");
    const dateStaticIcon = document.getElementById("dateStaticIcon");
    const slotLoadingIndicatorWrapper = document.getElementById("slotLoadingIndicatorWrapper");
    const slotStaticIcon = document.getElementById("slotStaticIcon");
    const dateInfoText = document.getElementById("dateInfo");
    const slotInfoText = document.getElementById("slotInfo");
    const generalFormError = document.getElementById("generalFormError");

    // Step Indicators
    const step1 = document.getElementById("step-1");
    const step2 = document.getElementById("step-2");
    const step3 = document.getElementById("step-3");

    // Agreement Checkbox & Submit Button
    const privacyCheckbox = document.getElementById("privacyAgreement");
    const submitButton = document.getElementById("submitButton");
    const submitButtonText = document.getElementById("submitButtonText");
    const submitButtonSpinner = document.getElementById("submitButtonSpinner");

    // State Variables
    let flatpickrInstance = null;
    let slotsDataCache = [];
    let emailDebounceTimer;
    let isFetchingPatientDetails = false; // Flag to prevent re-entrant calls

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
            if (isError && infoTextElement.classList.contains('text-danger')) {
                // Keep error message visible
            } else if (successMessage) {
                infoTextElement.textContent = successMessage;
                infoTextElement.classList.remove('d-none', 'text-danger', 'text-muted');
                infoTextElement.classList.add('text-success');
            } else if (!infoTextElement.textContent.includes("No slots") && !infoTextElement.classList.contains('text-danger')) {
                infoTextElement.classList.add('d-none');
            }
        }
    }

    function updateStepIndicator() {
        if (!step1 || !step2 || !step3) return;

        const patientDetailsFilled = firstNameInput.checkValidity() &&
                                   lastNameInput.checkValidity() &&
                                   phoneNumberInput.checkValidity() &&
                                   emailInput.checkValidity();
        const doctorSelected = doctorSelect.value !== "";
        const dateSelected = appointmentDateActualInput.value !== "" && flatpickrInstance && flatpickrInstance.selectedDates.length > 0;
        const timeSlotSelected = timeSlotSelect.value !== "" && !timeSlotSelect.disabled;

        [step1, step2, step3].forEach(step => step.classList.remove('active', 'completed'));

        step1.classList.add('active');
        if (patientDetailsFilled) {
            step1.classList.add('completed');
            step2.classList.add('active');
            if (doctorSelected && dateSelected && timeSlotSelected) {
                step2.classList.add('completed');
                step3.classList.add('active');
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
            return date.toLocaleTimeString('en-US', { hour: '2-digit', minute: '2-digit', hour12: true });
        } catch (e) {
            console.error("Time formatting error:", e);
            return "Invalid Time";
        }
    }

    // --- Flatpickr (Date Picker) Initialization and Logic ---
    function initializeFlatpickr(disableDates = []) {
        if (flatpickrInstance) {
            flatpickrInstance.destroy();
        }
        const offDaysSet = new Set(Array.isArray(disableDates) ? disableDates : []);

        flatpickrInstance = flatpickr(appointmentDateFlatpickrInput, {
            altInput: false,
            dateFormat: "Y-m-d",
            minDate: "today",
            disable: Array.from(offDaysSet),
            onDayCreate: function(dObj, dStr, fp, dayElem) {
                if (offDaysSet.has(dStr)) {
                    dayElem.classList.add("off-day");
                    dayElem.title = "Doctor is unavailable on this day.";
                }
            },
            onChange: function(selectedDates, dateStr, instance) {
                appointmentDateActualInput.value = dateStr;
                if (dateStr) {
                    fetchAvailableSlots();
                    appointmentDateFlatpickrInput.classList.remove('is-invalid');
                    appointmentDateFlatpickrInput.classList.add('is-valid');
                    document.getElementById('appointmentDateFlatpickr').nextElementSibling?.classList.remove('d-block');
                } else {
                    clearTimeSlots();
                    appointmentDateFlatpickrInput.classList.remove('is-valid', 'is-invalid');
                    appointmentDateActualInput.value = "";
                }
                checkFormValidityAndButtonState();
                updateStepIndicator();
            },
            onClose: function(selectedDates, dateStr, instance) {
                if (!dateStr && appointmentDateFlatpickrInput.hasAttribute('required')) {
                    appointmentDateFlatpickrInput.classList.add('is-invalid');
                     document.getElementById('appointmentDateFlatpickr').nextElementSibling?.classList.add('d-block');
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
            if (flatpickrInstance) flatpickrInstance.clear();
            return;
        }

        showLoading(dateLoadingIndicatorWrapper, dateStaticIcon, dateInfoText, "Loading doctor's schedule...");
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
            hideLoading(dateLoadingIndicatorWrapper, dateStaticIcon, dateInfoText, false, "Schedule loaded. Select a date.");
        } catch (error) {
            console.error("Error fetching doctor off days:", error);
            showGeneralError("Could not load doctor's schedule. Please try another doctor or refresh.");
            initializeFlatpickr([]);
            hideLoading(dateLoadingIndicatorWrapper, dateStaticIcon, dateInfoText, true);
            dateInfoText.textContent = "Error loading schedule.";
            dateInfoText.classList.remove('d-none', 'text-success');
            dateInfoText.classList.add('text-danger');
        } finally {
            appointmentDateFlatpickrInput.placeholder = doctorSelect.value ? "Select Date..." : "Select Doctor First...";
        }
    }

    // --- Time Slot Logic ---
    async function fetchAvailableSlots() {
        const doctorId = doctorSelect.value;
        const selectedDate = appointmentDateActualInput.value;
        clearTimeSlots();

        if (!doctorId || !selectedDate) {
            timeSlotSelect.innerHTML = '<option value="" disabled selected>Select Doctor & Date</option>';
            slotsDataCache = [];
            return;
        }

        showLoading(slotLoadingIndicatorWrapper, slotStaticIcon, slotInfoText, "Finding available slots...");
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
                slotsDataCache = await response.json();
            }

            timeSlotSelect.innerHTML = '<option value="" disabled selected>Select a Time Slot</option>';
            if (slotsDataCache.length === 0) {
                timeSlotSelect.innerHTML = '<option value="" disabled>No slots available for this date</option>';
                slotInfoText.textContent = "No slots available for this date.";
                slotInfoText.classList.remove('d-none', 'text-success');
                slotInfoText.classList.add('text-muted');
            } else {
                slotsDataCache.forEach(slot => {
                    const option = document.createElement("option");
                    option.value = slot.startTimestamp;
                    const startFormatted = formatTime(slot.startTimestamp);
                    const endFormatted = formatTime(slot.endTimestamp);
                    option.textContent = `${startFormatted} - ${endFormatted} (${slot.remainingCapacity} slots available)`;
                    timeSlotSelect.appendChild(option);
                });
                hideLoading(slotLoadingIndicatorWrapper, slotStaticIcon, slotInfoText, false, "Slots loaded. Select a time.");
            }
        } catch (error) {
            console.error("Error fetching time slots:", error);
            slotsDataCache = [];
            timeSlotSelect.innerHTML = '<option value="" disabled>Error loading slots</option>';
            slotInfoText.textContent = error.message || "Could not load slots.";
            slotInfoText.classList.remove('d-none', 'text-success');
            slotInfoText.classList.add('text-danger');
            hideLoading(slotLoadingIndicatorWrapper, slotStaticIcon, null, true);
        } finally {
            timeSlotSelect.disabled = slotsDataCache.length === 0;
            checkFormValidityAndButtonState();
            updateStepIndicator();
        }
    }

    function clearTimeSlots() {
        timeSlotSelect.innerHTML = '<option value="" disabled selected>Select Date First</option>';
        timeSlotSelect.disabled = true;
        startTimestampInput.value = '';
        timeSlotSelect.classList.remove('is-invalid', 'is-valid');
        document.getElementById('timeSlot').nextElementSibling?.classList.remove('d-block');
        slotsDataCache = [];
        hideLoading(slotLoadingIndicatorWrapper, slotStaticIcon, slotInfoText);
    }

    // --- Patient Details Auto-fill & Referral Logic ---
    async function fetchPatientDetails(email) {
        if (!email || !emailInput.checkValidity() || isFetchingPatientDetails) {
            if (!isFetchingPatientDetails) hideLoading(emailLoadingIndicatorWrapper, emailStaticIcon);
            return;
        }
        isFetchingPatientDetails = true;
        showLoading(emailLoadingIndicatorWrapper, emailStaticIcon);
        patientNotification?.classList.add("d-none");

        try {
            const response = await fetch(`/api/patients?email=${encodeURIComponent(email)}`);
            if (!response.ok && response.status !== 404) {
                const errorText = await response.text().catch(() => `Status ${response.status}`);
                throw new Error(`Patient lookup failed: ${errorText}`);
            }
            if (response.status === 404) {
                console.log("Patient not found by email. New patient entry.");
                return; // Let user continue typing new details
            }

            const contentType = response.headers.get("content-type");
            if (contentType && contentType.includes("application/json")) {
                const patient = await response.json();
                if (patient && patient.patientId) {
                    firstNameInput.value = patient.firstName || '';
                    lastNameInput.value = patient.lastName || '';
                    phoneNumberInput.value = patient.phoneNumber || '';
                    if (patient.dateOfBirth) {
                        dateOfBirthInput.value = patient.dateOfBirth;
                    } else {
                        dateOfBirthInput.value = '';
                    }

                    // Update validation styling for auto-filled fields, EXCLUDING emailInput
                    [firstNameInput, lastNameInput, phoneNumberInput, dateOfBirthInput].forEach(el => {
                        if (el.value && el.checkValidity()) el.classList.add('is-valid');
                        else el.classList.remove('is-valid');
                        // Do NOT dispatch 'input' event here to prevent loops
                        // Instead, directly update classes and call checkFormValidityAndButtonState
                        el.classList.toggle('is-invalid', !el.checkValidity() && el.value !== "");
                        el.nextElementSibling?.classList.toggle('d-block', !el.checkValidity() && el.value !== "");

                    });
                    // Style emailInput separately without dispatching event
                    if (emailInput.value && emailInput.checkValidity()) emailInput.classList.add('is-valid');

                    patientNotification?.classList.remove("d-none");
                    setTimeout(() => patientNotification?.classList.add("d-none"), 7000);
                }
            }
        } catch (error) {
            console.error("Error during patient lookup:", error);
        } finally {
            hideLoading(emailLoadingIndicatorWrapper, emailStaticIcon);
            isFetchingPatientDetails = false;
            checkFormValidityAndButtonState(); // Re-check form validity after auto-fill
        }
    }


    async function fetchAndDisplayPatientReferrals(email) {
        if (!email || !emailInput.checkValidity()) {
            dynamicPendingDoctorReferralsSection?.classList.add('d-none');
            return;
        }

        try {
            const response = await fetch(`/api/patient/referrals-by-email?email=${encodeURIComponent(email)}`);
            if (!response.ok) {
                console.error("Failed to fetch referrals:", response.status);
                dynamicPendingDoctorReferralsSection?.classList.add('d-none');
                return;
            }
            const referralsData = await response.json(); // Expects PatientReferralsResponseDTO with ReferralApiDTO

            if (fulfillingReferralSelect) {
                fulfillingReferralSelect.innerHTML = '<option value="">-- I\'m not fulfilling a specific referral --</option>';
                if (referralsData && referralsData.pendingDoctorReferrals && referralsData.pendingDoctorReferrals.length > 0) {
                    referralsData.pendingDoctorReferrals.forEach(referral => { // referral is now ReferralApiDTO
                        const option = document.createElement('option');
                        option.value = referral.referralId;
                        option.dataset.referredDoctorId = referral.referredToInternalDoctor?.doctorId;
                        option.dataset.reason = referral.reasonForReferral;
                        let referredDoctorText = "N/A";
                        if (referral.referredToInternalDoctor) {
                            referredDoctorText = `Dr. ${referral.referredToInternalDoctor.firstName || ''} ${referral.referredToInternalDoctor.lastName || ''} (${referral.referredToInternalDoctor.specialization || 'No Specialization'})`;
                        }
                        option.textContent = `Referral to ${referredDoctorText} - Reason: ${referral.reasonForReferral || 'N/A'} (Dated: ${new Date(referral.referralDate).toLocaleDateString('en-CA')})`;
                        fulfillingReferralSelect.appendChild(option);
                    });
                    dynamicPendingDoctorReferralsSection?.classList.remove('d-none');
                    noDoctorReferralsMessage?.classList.add('d-none');
                } else {
                    dynamicPendingDoctorReferralsSection?.classList.remove('d-none');
                    noDoctorReferralsMessage?.classList.remove('d-none');
                }
            }
            const staticReferralSection = document.getElementById('pending-doctor-referrals-section');
            if (staticReferralSection && dynamicPendingDoctorReferralsSection && !dynamicPendingDoctorReferralsSection.classList.contains('d-none')) {
                if (!referralsData || !referralsData.pendingDoctorReferrals || referralsData.pendingDoctorReferrals.length === 0) {
                    staticReferralSection.classList.add('d-none');
                }
            }
        } catch (error) {
            console.error("Error fetching or processing patient referrals:", error);
            dynamicPendingDoctorReferralsSection?.classList.add('d-none');
        }
    }

    // --- Form Validation and State Management ---
    function checkFormValidityAndButtonState() {
        const isPrivacyAgreed = privacyCheckbox ? privacyCheckbox.checked : true;
        const formIsValid = form.checkValidity();
        submitButton.disabled = !(isPrivacyAgreed && formIsValid);
    }

    // --- Event Listeners ---
    doctorSelect?.addEventListener("change", function () {
        fetchDoctorOffDays(this.value);
        clearTimeSlots();
        appointmentDateFlatpickrInput.value = '';
        appointmentDateActualInput.value = '';
        if (flatpickrInstance) flatpickrInstance.clear();
        this.classList.remove('is-invalid');
        this.value ? this.classList.add('is-valid') : this.classList.remove('is-valid');
        appointmentDateFlatpickrInput.classList.remove('is-valid', 'is-invalid');
        document.getElementById('doctor').nextElementSibling?.classList.remove('d-block');
        checkFormValidityAndButtonState();
        updateStepIndicator();
    });

    timeSlotSelect?.addEventListener("change", function () {
        startTimestampInput.value = this.value || '';
        this.classList.remove('is-invalid');
        this.value ? this.classList.add('is-valid') : this.classList.remove('is-valid');
        document.getElementById('timeSlot').nextElementSibling?.classList.remove('d-block');
        checkFormValidityAndButtonState();
        updateStepIndicator();
    });

    emailInput?.addEventListener('input', function() {
        clearTimeout(emailDebounceTimer);
        const emailValue = this.value.trim();
        if (this.willValidate) {
            this.checkValidity() ? this.classList.remove('is-invalid') : this.classList.add('is-invalid');
            if (this.value === "") {
                 this.classList.remove('is-invalid', 'is-valid');
                 dynamicPendingDoctorReferralsSection?.classList.add('d-none');
            } else if (this.checkValidity()) {
                this.classList.add('is-valid');
            }
            this.nextElementSibling?.classList.toggle('d-block', !this.checkValidity() && this.value !== "");
        }
        if (emailValue.length > 3 && emailValue.includes('@') && this.checkValidity()) {
            emailDebounceTimer = setTimeout(() => {
                if (!isFetchingPatientDetails) { // Check flag before fetching
                    fetchPatientDetails(emailValue);
                    fetchAndDisplayPatientReferrals(emailValue);
                }
            }, 750);
        } else {
             dynamicPendingDoctorReferralsSection?.classList.add('d-none');
        }
        checkFormValidityAndButtonState();
        updateStepIndicator();
    });

    fulfillingReferralSelect?.addEventListener('change', function() {
        const selectedOption = this.options[this.selectedIndex];
        const referredDoctorId = selectedOption.dataset.referredDoctorId;
        const referralReason = selectedOption.dataset.reason;

        if (referredDoctorId && doctorSelect.value !== referredDoctorId) {
            doctorSelect.value = referredDoctorId;
            doctorSelect.dispatchEvent(new Event('change', { bubbles: true }));
            doctorSelect.classList.add('is-valid');
            doctorSelect.classList.remove('is-invalid');
            document.getElementById('doctor').nextElementSibling?.classList.remove('d-block');
        } else if (!referredDoctorId && doctorSelect.value && this.dataset.lastSelectedReferralDoctorId === doctorSelect.value) {
            doctorSelect.value = "";
            doctorSelect.dispatchEvent(new Event('change'));
            doctorSelect.classList.remove('is-valid', 'is-invalid');
        }
        this.dataset.lastSelectedReferralDoctorId = referredDoctorId || "";

        if (referralReason) {
            reasonInput.value = "Fulfilling referral: " + referralReason;
        } else if (reasonInput.value.startsWith("Fulfilling referral: ")) {
            reasonInput.value = "";
        }
        reasonInput.dispatchEvent(new Event('input', { bubbles: true }));
        if (reasonInput.value) {
            reasonInput.classList.add('is-valid');
            reasonInput.classList.remove('is-invalid');
            document.getElementById('reason').nextElementSibling.nextElementSibling?.classList.remove('d-block');
        }
        updateStepIndicator();
        checkFormValidityAndButtonState();
    });

    if (reasonInput && charCounter) {
        reasonInput.addEventListener('input', () => {
            const currentLength = reasonInput.value.length;
            charCounter.textContent = `${currentLength}/500`;
            reasonInput.classList.toggle('is-invalid', currentLength > 500 || (reasonInput.required && currentLength === 0));
            charCounter.classList.toggle('text-danger', currentLength > 500);
            document.getElementById('reason').nextElementSibling.nextElementSibling?.classList.toggle('d-block', !reasonInput.checkValidity());
            checkFormValidityAndButtonState();
            updateStepIndicator();
        });
    }

    [firstNameInput, lastNameInput, phoneNumberInput, dateOfBirthInput].forEach(input => {
        input?.addEventListener('input', function() {
            if (this.willValidate) {
                this.checkValidity() ? this.classList.remove('is-invalid') : this.classList.add('is-invalid');
                if (this.value === "" && !this.required) this.classList.remove('is-invalid', 'is-valid');
                else if (this.checkValidity() && this.value !== "") this.classList.add('is-valid');
                this.nextElementSibling?.classList.toggle('d-block', !this.checkValidity() && this.value !== "");
            }
            checkFormValidityAndButtonState();
            updateStepIndicator();
        });
    });

    privacyCheckbox?.addEventListener('change', function() {
        checkFormValidityAndButtonState();
    });

    form.addEventListener('submit', function (event) {
        clearGeneralError();
        let isFormValidOverall = form.checkValidity();
        let referralDoctorMatch = true;

        if (fulfillingReferralSelect && fulfillingReferralSelect.value) {
            const selectedReferralOption = fulfillingReferralSelect.options[fulfillingReferralSelect.selectedIndex];
            const referredDoctorIdInSelection = selectedReferralOption.dataset.referredDoctorId;
            const currentlySelectedDoctorId = doctorSelect.value;
            if (referredDoctorIdInSelection && currentlySelectedDoctorId !== referredDoctorIdInSelection) {
                referralDoctorMatch = false;
                isFormValidOverall = false;
                showGeneralError(
                    `Doctor Mismatch: The selected doctor for the appointment does not match the doctor in your chosen referral. 
                    Please book with the referred doctor or de-select the referral option.`
                );
                doctorSelect.classList.add('is-invalid');
                fulfillingReferralSelect.classList.add('is-invalid');
            } else {
                 doctorSelect.classList.remove('is-invalid');
                 fulfillingReferralSelect.classList.remove('is-invalid');
            }
        }
        
        if (!isFormValidOverall || (privacyCheckbox && !privacyCheckbox.checked) || !referralDoctorMatch) {
            event.preventDefault();
            event.stopPropagation();

            if (!referralDoctorMatch) {
                doctorSelect.focus();
            } else if (privacyCheckbox && !privacyCheckbox.checked) {
                 showGeneralError("You must agree to the Data Privacy Act to proceed.");
                 privacyCheckbox.classList.add('is-invalid');
                 privacyCheckbox.focus();
            } else {
                showGeneralError("Please correct the errors highlighted and ensure all required fields are filled.");
            }

            Array.from(form.elements).forEach(el => {
                if (el.willValidate && !el.checkValidity()) {
                    el.classList.add('is-invalid');
                    el.nextElementSibling?.classList.add('d-block');
                }
            });
            const firstInvalidField = Array.from(form.elements).find(el => el.classList.contains('is-invalid'));
            firstInvalidField?.focus();

        } else {
            submitButtonText.textContent = 'Booking...';
            submitButtonSpinner.classList.remove('d-none');
            submitButton.disabled = true;
        }
        form.classList.add('was-validated');
    }, false);

    // --- Initial Page Setup ---
    initializeFlatpickr([]);
    clearTimeSlots();
    checkFormValidityAndButtonState();
    updateStepIndicator();
    if(document.getElementById('currentYear')) {
        document.getElementById('currentYear').textContent = new Date().getFullYear();
    }

    const urlParams = new URLSearchParams(window.location.search);
    const prefillEmail = urlParams.get('patientEmail');
    if (prefillEmail && emailInput) {
        emailInput.value = prefillEmail;
        // Trigger input event to fetch details and referrals
        emailInput.dispatchEvent(new Event('input', { bubbles: true }));
    } else if (emailInput && emailInput.value) {
        // If email is pre-filled by Thymeleaf, also trigger fetches
        emailInput.dispatchEvent(new Event('input', { bubbles: true }));
    } else {
        dynamicPendingDoctorReferralsSection?.classList.add('d-none');
    }
});

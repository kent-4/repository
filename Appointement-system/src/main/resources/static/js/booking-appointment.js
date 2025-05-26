// File: booking-appointment.js

document.addEventListener("DOMContentLoaded", function () {
    // --- DOM Element Selection ---
    const form = document.getElementById("bookAppointmentForm");
    if (!form) {
        console.error("Booking form with ID 'bookAppointmentForm' not found. Script will not run.");
        return;
    }

    const firstNameInput = document.getElementById("firstName");
    const lastNameInput = document.getElementById("lastName");
    const dateOfBirthInput = document.getElementById("dateOfBirth");
    const phoneNumberInput = document.getElementById("phoneNumber");
    const emailInput = document.getElementById("email");

    const doctorSelect = document.getElementById("doctor");
    const appointmentDateFlatpickrInput = document.getElementById("appointmentDateFlatpickr");
    const appointmentDateActualInput = document.getElementById("appointmentDateActual");
    const timeSlotSelect = document.getElementById("timeSlot");
    const startTimestampInput = document.getElementById("startTimestamp");
    const reasonInput = document.getElementById("reason");
    const charCounter = document.getElementById("charCounter");

    const fulfillingReferralSelect = document.getElementById('fulfillingReferralId');
    const dynamicPendingDoctorReferralsSection = document.getElementById('dynamic-pending-doctor-referrals-section');
    const noDoctorReferralsMessage = document.getElementById('no-doctor-referrals-message');
    let referralFeedbackElement = document.getElementById('referralSelectionFeedback'); // Initialize globally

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

    const step1 = document.getElementById("step-1");
    const step2 = document.getElementById("step-2");
    const step3 = document.getElementById("step-3");

    const privacyCheckbox = document.getElementById("privacyAgreement");
    const submitButton = document.getElementById("submitButton");
    const submitButtonText = document.getElementById("submitButtonText");
    const submitButtonSpinner = document.getElementById("submitButtonSpinner");

    let flatpickrInstance = null;
    let slotsDataCache = [];
    let emailDebounceTimer;
    let isFetchingPatientDetails = false;

    // --- Helper Functions (showLoading, hideLoading, updateStepIndicator, showGeneralError, clearGeneralError, formatTime) ---
    // (Keep existing helper functions as they are)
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
                // Keep error message visible if it's an error
            } else if (successMessage) {
                infoTextElement.textContent = successMessage;
                infoTextElement.classList.remove('d-none', 'text-danger', 'text-muted');
                infoTextElement.classList.add('text-success');
            } else if (!infoTextElement.textContent.includes("No slots") && !infoTextElement.classList.contains('text-danger') && !infoTextElement.textContent.includes("Error loading")) {
                infoTextElement.classList.add('d-none'); // Hide if not "No slots" and not an active error message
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


    // --- New function to fetch combined doctor calendar data (off-days and schedule rules) ---
    async function fetchDoctorCalendarData(doctorId) {
        if (!doctorId) {
            initializeFlatpickr([], []); // Initialize with empty off-days and rules
            appointmentDateFlatpickrInput.placeholder = "Select Doctor First...";
            appointmentDateActualInput.value = "";
            if (flatpickrInstance) flatpickrInstance.clear();
            clearTimeSlots();
            return;
        }

        showLoading(dateLoadingIndicatorWrapper, dateStaticIcon, dateInfoText, "Loading doctor's schedule...");
        appointmentDateFlatpickrInput.disabled = true;

        try {
            const [offDaysResponse, scheduleRulesResponse] = await Promise.all([
                fetch(`/api/doctors/${doctorId}/off-days`),
                fetch(`/api/doctors/${doctorId}/schedule-rules`)
            ]);

            if (!offDaysResponse.ok) {
                const errorText = await offDaysResponse.text().catch(() => `Status ${offDaysResponse.status}`);
                throw new Error(`Failed to fetch off-days: ${errorText}`);
            }
            let offDays = [];
            const offDaysContentType = offDaysResponse.headers.get("content-type");
            if (offDaysContentType && offDaysContentType.includes("application/json")) {
                offDays = await offDaysResponse.json();
            }

            if (!scheduleRulesResponse.ok) {
                const errorText = await scheduleRulesResponse.text().catch(() => `Status ${scheduleRulesResponse.status}`);
                throw new Error(`Failed to fetch schedule rules: ${errorText}`);
            }
            let scheduleRules = [];
            const scheduleRulesContentType = scheduleRulesResponse.headers.get("content-type");
            if (scheduleRulesContentType && scheduleRulesContentType.includes("application/json")) {
                scheduleRules = await scheduleRulesResponse.json();
            }
            
            initializeFlatpickr(Array.isArray(offDays) ? offDays : [], Array.isArray(scheduleRules) ? scheduleRules : []);
            hideLoading(dateLoadingIndicatorWrapper, dateStaticIcon, dateInfoText, false, "Schedule loaded. Select a date.");

        } catch (error) {
            console.error("Error fetching doctor calendar data:", error);
            showGeneralError("Could not load doctor's schedule. Please try another doctor or refresh.");
            initializeFlatpickr([], []);
            hideLoading(dateLoadingIndicatorWrapper, dateStaticIcon, dateInfoText, true);
            dateInfoText.textContent = "Error loading schedule.";
            dateInfoText.classList.remove('d-none', 'text-success');
            dateInfoText.classList.add('text-danger');
        } finally {
            appointmentDateFlatpickrInput.placeholder = doctorSelect.value ? "Select Date..." : "Select Doctor First...";
            appointmentDateFlatpickrInput.disabled = !doctorSelect.value;
            clearTimeSlots(); 
        }
    }

    // --- Updated Flatpickr Initialization ---
	function initializeFlatpickr(offDaysArray = [], scheduleRulesArray = []) {
	        if (flatpickrInstance) {
	            flatpickrInstance.destroy();
	        }
	        const offDaysSet = new Set(Array.isArray(offDaysArray) ? offDaysArray : []);
	        
	        const rulesByDay = new Map();
	        if(Array.isArray(scheduleRulesArray)) {
	            scheduleRulesArray.forEach(rule => {
	                if (rule.dayOfWeek) { 
	                    rulesByDay.set(rule.dayOfWeek.toUpperCase(), rule); 
	                }
	            });
	        }

	        // Get today's date, normalized to the beginning of the day for correct comparison
	        const today = new Date();
	        today.setHours(0, 0, 0, 0);

	        flatpickrInstance = flatpickr(appointmentDateFlatpickrInput, {
	            altInput: false,
	            dateFormat: "Y-m-d",
	            minDate: "today", // This already prevents selection of past dates
	            disable: [
	                function(date) {
	                    const dateStr = flatpickr.formatDate(date, "Y-m-d");
	                    if (offDaysSet.has(dateStr)) {
	                        return true; // Disable if it's an off-day
	                    }
	                    // Check against schedule rules
	                    const dayOfWeekJS = date.getDay(); // 0 for Sunday, 1 for Monday, ..., 6 for Saturday
	                    const dayOfWeekJavaNames = ["SUNDAY", "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY"];
	                    const dayOfWeekJavaStr = dayOfWeekJavaNames[dayOfWeekJS];
	                    
	                    // If no rule for this day of the week, disable it.
	                    // This also implicitly handles past dates because minDate is "today".
	                    // However, the primary role of disable here is for off-days and non-scheduled weekdays.
	                    if (!rulesByDay.has(dayOfWeekJavaStr)) {
	                         return true; 
	                    }
	                    return false; // Otherwise, the day is potentially selectable
	                }
	            ],
	            onDayCreate: function(dObj, dStr, fp, dayElem) {
	                const dateStrYMD = flatpickr.formatDate(dayElem.dateObj, "Y-m-d");
	                
	                // Style for Off-Days
	                if (offDaysSet.has(dateStrYMD)) {
	                    dayElem.classList.add("off-day");
	                    dayElem.title = "Doctor is unavailable (off-day).";
	                    return; // No further styling if it's an off-day
	                }

	                // Determine if the day is part of the recurring schedule
	                const dayOfWeekJS = dayElem.dateObj.getDay();
	                const dayOfWeekJavaNames = ["SUNDAY", "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY"];
	                const dayOfWeekJavaStr = dayOfWeekJavaNames[dayOfWeekJS];

	                if (rulesByDay.has(dayOfWeekJavaStr)) {
	                    // NEW LOGIC: Only add 'scheduled-day' class if the date is today or in the future
	                    if (dayElem.dateObj >= today) { 
	                        dayElem.classList.add("scheduled-day");
	                        dayElem.title = "Doctor is scheduled to work. Click to see available slots.";
	                    } else {
	                        // For past dates that were on schedule but not off-days
	                        dayElem.title = "Doctor was scheduled on this day (past).";
	                        // Optionally add a different class for past scheduled days if needed for styling
	                        // dayElem.classList.add("past-scheduled-day"); 
	                    }
	                } else {
	                     // This day is not part of the recurring schedule (and not an off-day)
	                     // It should already be disabled by the `disable` function and minDate.
	                     dayElem.title = "Doctor is not scheduled on this day.";
	                }
	            },
	            onChange: function(selectedDates, dateStr, instance) {
	                appointmentDateActualInput.value = dateStr;
	                if (dateStr) {
	                    fetchAvailableSlots();
	                    appointmentDateFlatpickrInput.classList.remove('is-invalid');
	                    appointmentDateFlatpickrInput.classList.add('is-valid');
	                    const feedbackEl = document.getElementById('appointmentDateFlatpickr').nextElementSibling;
	                    if (feedbackEl && feedbackEl.classList.contains('invalid-feedback')) {
	                        feedbackEl.classList.remove('d-block');
	                        feedbackEl.style.display = 'none';
	                    }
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
	                     const feedbackEl = document.getElementById('appointmentDateFlatpickr').nextElementSibling;
	                     if (feedbackEl && feedbackEl.classList.contains('invalid-feedback')) {
	                         feedbackEl.classList.add('d-block');
	                         feedbackEl.style.display = 'block';
	                     }
	                }
	                updateStepIndicator();
	            }
	        });
	        appointmentDateFlatpickrInput.placeholder = doctorSelect.value ? "Select Date..." : "Select Doctor First...";
	    }

    // --- Time Slot Logic (fetchAvailableSlots, clearTimeSlots - keep as is) ---
    async function fetchAvailableSlots() {
        const doctorId = doctorSelect.value;
        const selectedDate = appointmentDateActualInput.value;
        clearTimeSlots(); // Clear previous slots and hide loading messages initially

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
        const feedbackEl = document.getElementById('timeSlot')?.nextElementSibling;
         if (feedbackEl && feedbackEl.classList.contains('invalid-feedback')) {
            feedbackEl.classList.remove('d-block');
            feedbackEl.style.display = 'none';
        }
        slotsDataCache = [];
        hideLoading(slotLoadingIndicatorWrapper, slotStaticIcon, slotInfoText);
    }


    // --- Patient Details Auto-fill & Referral Logic (fetchPatientDetails, fetchAndDisplayPatientReferrals - keep as is) ---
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
                return; 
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

                    [firstNameInput, lastNameInput, phoneNumberInput, dateOfBirthInput].forEach(el => {
                        if (el.value && el.checkValidity()) el.classList.add('is-valid');
                        else el.classList.remove('is-valid');
                        el.classList.toggle('is-invalid', !el.checkValidity() && el.value !== "");
                        const feedback = el.nextElementSibling;
                        if(feedback && feedback.classList.contains('invalid-feedback')){
                           feedback.classList.toggle('d-block', !el.checkValidity() && el.value !== "");
                           feedback.style.display = (!el.checkValidity() && el.value !== "") ? 'block' : 'none';
                        }
                    });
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
            checkFormValidityAndButtonState(); 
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
            const referralsData = await response.json();

            if (fulfillingReferralSelect) {
                fulfillingReferralSelect.innerHTML = '<option value="">-- I\'m not fulfilling a specific referral --</option>';
                if (referralsData && referralsData.pendingDoctorReferrals && referralsData.pendingDoctorReferrals.length > 0) {
                    referralsData.pendingDoctorReferrals.forEach(referral => {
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
                } else {
                     staticReferralSection.classList.add('d-none'); // Hide static if dynamic is shown
                }
            }
        } catch (error) {
            console.error("Error fetching or processing patient referrals:", error);
            dynamicPendingDoctorReferralsSection?.classList.add('d-none');
        }
    }


    // --- Form Validation and State Management (checkFormValidityAndButtonState - keep as is) ---
     function checkFormValidityAndButtonState() {
        const isPrivacyAgreed = privacyCheckbox ? privacyCheckbox.checked : true;
        const formIsValid = form.checkValidity(); // This checks native HTML5 validation constraints
        submitButton.disabled = !(isPrivacyAgreed && formIsValid);
    }


    // --- Event Listeners ---
    // Update doctorSelect event listener to call the new fetchDoctorCalendarData
    doctorSelect?.addEventListener("change", function () {
        fetchDoctorCalendarData(this.value); // Calls the new function
        // clearTimeSlots, flatpickr.clear, etc., are handled within fetchDoctorCalendarData
        this.classList.remove('is-invalid');
        this.value ? this.classList.add('is-valid') : this.classList.remove('is-valid');
        appointmentDateFlatpickrInput.classList.remove('is-valid', 'is-invalid'); // Reset date picker validation styling
        const feedbackEl = document.getElementById('doctor')?.nextElementSibling;
         if (feedbackEl && feedbackEl.classList.contains('invalid-feedback')) {
            feedbackEl.classList.remove('d-block');
            feedbackEl.style.display = 'none';
        }
        checkFormValidityAndButtonState();
        updateStepIndicator();
    });

    // (Keep other event listeners: timeSlotSelect, emailInput, fulfillingReferralSelect, reasonInput, other patient inputs, privacyCheckbox, form submit)
    timeSlotSelect?.addEventListener("change", function () {
        startTimestampInput.value = this.value || '';
        this.classList.remove('is-invalid');
        this.value ? this.classList.add('is-valid') : this.classList.remove('is-valid');
        const feedbackEl = document.getElementById('timeSlot')?.nextElementSibling;
         if (feedbackEl && feedbackEl.classList.contains('invalid-feedback')) {
            feedbackEl.classList.remove('d-block');
            feedbackEl.style.display = 'none';
        }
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
            const feedbackEl = this.nextElementSibling?.nextElementSibling; // Assuming spinner is between input and feedback
            if(feedbackEl && feedbackEl.classList.contains('invalid-feedback')){
                feedbackEl.classList.toggle('d-block', !this.checkValidity() && this.value !== "");
                feedbackEl.style.display = (!this.checkValidity() && this.value !== "") ? 'block' : 'none';
            }
        }
        if (emailValue.length > 3 && emailValue.includes('@') && this.checkValidity()) {
            emailDebounceTimer = setTimeout(() => {
                if (!isFetchingPatientDetails) {
                    fetchPatientDetails(emailValue);
                    fetchAndDisplayPatientReferrals(emailValue);
                }
            }, 750);
        } else {
             dynamicPendingDoctorReferralsSection?.classList.add('d-none');
             if (referralFeedbackElement) referralFeedbackElement.classList.add('d-none'); // Hide referral feedback too
        }
        checkFormValidityAndButtonState();
        updateStepIndicator();
    });
    
    fulfillingReferralSelect?.addEventListener('change', function() {
        const selectedOption = this.options[this.selectedIndex];
        const referredDoctorId = selectedOption.dataset.referredDoctorId;
        const referralReason = selectedOption.dataset.reason;

        let currentReferralFeedbackElement = document.getElementById('referralSelectionFeedback'); // Default to static
        if (dynamicPendingDoctorReferralsSection && !dynamicPendingDoctorReferralsSection.classList.contains('d-none')) {
            currentReferralFeedbackElement = document.getElementById('dynamicReferralSelectionFeedback');
        }


        if (referredDoctorId && doctorSelect.value !== referredDoctorId) {
            doctorSelect.value = referredDoctorId;
            doctorSelect.dispatchEvent(new Event('change', { bubbles: true }));
            doctorSelect.classList.add('is-valid');
            doctorSelect.classList.remove('is-invalid');
            const doctorFeedback = document.getElementById('doctor')?.nextElementSibling;
            if (doctorFeedback && doctorFeedback.classList.contains('invalid-feedback')) {
                doctorFeedback.classList.remove('d-block');
                doctorFeedback.style.display = 'none';
            }
        } else if (!referredDoctorId && doctorSelect.value && this.dataset.lastSelectedReferralDoctorId === doctorSelect.value) {
            doctorSelect.value = "";
            doctorSelect.dispatchEvent(new Event('change'));
            doctorSelect.classList.remove('is-valid', 'is-invalid');
        }
        this.dataset.lastSelectedReferralDoctorId = referredDoctorId || "";

        if (referralReason && selectedOption.value) { // Only prefill if a referral is actually selected
            reasonInput.value = "Fulfilling referral: " + referralReason;
        } else if (reasonInput.value.startsWith("Fulfilling referral: ")) {
            reasonInput.value = "";
        }
        reasonInput.dispatchEvent(new Event('input', { bubbles: true }));
        if (reasonInput.value) {
            reasonInput.classList.add('is-valid');
            reasonInput.classList.remove('is-invalid');
            const reasonFeedback = document.getElementById('reason')?.nextElementSibling?.nextElementSibling;
             if (reasonFeedback && reasonFeedback.classList.contains('invalid-feedback')) {
                reasonFeedback.classList.remove('d-block');
                reasonFeedback.style.display = 'none';
            }
        }
        
        if (currentReferralFeedbackElement) {
            if (selectedOption.value && (referredDoctorId || referralReason) ) {
                currentReferralFeedbackElement.textContent = "Doctor and/or reason fields have been pre-filled based on your referral selection.";
                currentReferralFeedbackElement.classList.remove('d-none');
            } else {
                currentReferralFeedbackElement.classList.add('d-none');
                currentReferralFeedbackElement.textContent = '';
            }
        }
        
        updateStepIndicator();
        checkFormValidityAndButtonState();
    });

    if (reasonInput && charCounter) {
        reasonInput.addEventListener('input', () => {
            const currentLength = reasonInput.value.length;
            charCounter.textContent = `${currentLength}/500`;
            reasonInput.classList.toggle('is-invalid', currentLength > 500 || (reasonInput.required && currentLength === 0 && reasonInput.classList.contains('was-validated')));
            charCounter.classList.toggle('text-danger', currentLength > 500);
            const feedbackEl = document.getElementById('reason')?.nextElementSibling?.nextElementSibling;
            if(feedbackEl && feedbackEl.classList.contains('invalid-feedback')){
                feedbackEl.classList.toggle('d-block', !reasonInput.checkValidity() && reasonInput.classList.contains('was-validated'));
                feedbackEl.style.display = (!reasonInput.checkValidity() && reasonInput.classList.contains('was-validated')) ? 'block' : 'none';
            }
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
                
                const feedbackEl = this.nextElementSibling;
                if(feedbackEl && feedbackEl.classList.contains('invalid-feedback')){
                    feedbackEl.classList.toggle('d-block', !this.checkValidity() && (this.required || this.value !== ""));
                     feedbackEl.style.display = (!this.checkValidity() && (this.required || this.value !== "")) ? 'block' : 'none';
                }
            }
            checkFormValidityAndButtonState();
            updateStepIndicator();
        });
    });
    
    privacyCheckbox?.addEventListener('change', function() {
        if (this.checked) {
            this.classList.remove('is-invalid');
            const feedbackEl = this.closest('.form-check').querySelector('.invalid-feedback');
            if (feedbackEl) {
                 feedbackEl.classList.remove('d-block');
                 feedbackEl.style.display = 'none';
            }
        }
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
                 const feedbackEl = privacyCheckbox.closest('.form-check').querySelector('.invalid-feedback');
                 if(feedbackEl) {
                    feedbackEl.classList.add('d-block');
                    feedbackEl.style.display = 'block';
                 }
                 privacyCheckbox.focus();
            } else {
                showGeneralError("Please correct the errors highlighted and ensure all required fields are filled.");
            }
            
            Array.from(form.elements).forEach(el => {
                if (el.willValidate && !el.checkValidity()) {
                    el.classList.add('is-invalid');
                    const feedback = el.nextElementSibling;
                     if(feedback && feedback.classList.contains('invalid-feedback')){
                         feedback.classList.add('d-block');
                         feedback.style.display = 'block';
                     }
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
    initializeFlatpickr([], []); // Initialize with empty data, will be populated on doctor selection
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
        emailInput.dispatchEvent(new Event('input', { bubbles: true }));
    } else if (emailInput && emailInput.value) {
        emailInput.dispatchEvent(new Event('input', { bubbles: true }));
    } else {
        dynamicPendingDoctorReferralsSection?.classList.add('d-none');
    }
});
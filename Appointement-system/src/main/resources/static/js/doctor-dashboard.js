// File: Appointement-system/src/main/resources/static/js/doctor-dashboard.js

document.addEventListener('DOMContentLoaded', function() {
    // Preserve filter selections when page reloads
    const urlParams = new URLSearchParams(window.location.search);
    const filterStatusEl = document.getElementById('filterStatus');
    const filterPeriodEl = document.getElementById('filterPeriod');
    const sortOrderEl = document.getElementById('sortOrder');
    const searchTermEl = document.getElementById('searchTerm');

    if (urlParams.has('status') && filterStatusEl) {
        filterStatusEl.value = urlParams.get('status');
    }
    if (urlParams.has('period') && filterPeriodEl) {
        filterPeriodEl.value = urlParams.get('period');
    }
    if (urlParams.has('sort') && sortOrderEl) {
        sortOrderEl.value = urlParams.get('sort');
    }
    if (urlParams.has('search') && searchTermEl) {
        searchTermEl.value = urlParams.get('search');
    }

    if (searchTermEl) {
        searchTermEl.addEventListener('keyup', function(event) {
            if (event.key === 'Enter') {
                document.getElementById('filterForm').submit();
            }
        });
    }

    document.querySelectorAll('.action-button').forEach(button => {
        button.addEventListener('click', function(event) {
            event.preventDefault();
            const formaction = this.dataset.formaction;
            const appointmentId = this.dataset.appointmentId;
            const confirmMessage = this.dataset.confirmMessage;

            if (!formaction || !appointmentId) {
                console.error('Button is missing data-formaction or data-appointment-id attribute.');
                return;
            }
            if (confirmMessage && !confirm(confirmMessage)) {
                return;
            }
            const form = document.getElementById('actionForm-' + appointmentId);
            if (form) {
                form.action = formaction;
                form.submit();
            } else {
                console.error('Action form not found for ID:', appointmentId);
                alert('An error occurred. Could not find the action form.');
            }
        });
    });

    const patientHistoryModalElement = document.getElementById('patientHistoryModal');
    const patientHistoryModal = patientHistoryModalElement ? new bootstrap.Modal(patientHistoryModalElement) : null;
    const patientHistoryModalLabel = document.getElementById('patientHistoryModalLabel');
    const patientHistoryModalBody = document.getElementById('patientHistoryModalBody');

    document.querySelectorAll('.view-patient-history-btn').forEach(button => {
        button.addEventListener('click', function() {
            const patientId = this.dataset.patientId;
            const patientName = this.dataset.patientName;

            if (!patientId || !patientName) {
                console.error('Patient ID or Name not found for history button.');
                if (patientHistoryModalBody) {
                    patientHistoryModalBody.innerHTML = '<div class="alert alert-warning">Could not load patient history: Missing patient information.</div>';
                }
                if (patientHistoryModal) patientHistoryModal.show();
                return;
            }
            
            if (patientHistoryModalLabel) {
                patientHistoryModalLabel.textContent = `Clinical History for: ${patientName}`;
            }
            if (patientHistoryModalBody) {
                patientHistoryModalBody.innerHTML = `
                    <div class="text-center">
                        <div class="spinner-border text-primary" role="status">
                            <span class="visually-hidden">Loading...</span>
                        </div>
                        <p class="mt-2">Loading history for ${patientName}...</p>
                    </div>`;
            }
            
            if(patientHistoryModal) patientHistoryModal.show();

            fetch(`/doctor/api/patient/${patientId}/history`)
                .then(response => {
                    if (!response.ok) {
                        return response.json().catch(() => null).then(errorData => {
                            const message = errorData?.message || response.statusText || `Server error ${response.status}`;
                            throw new Error(message);
                        });
                    }
                    return response.json();
                })
                .then(historyData => {
                    if (patientHistoryModalBody) {
                        renderPatientHistory(historyData, patientHistoryModalBody);
                    }
                })
                .catch(error => {
                    console.error('Error fetching patient history:', error);
                    if (patientHistoryModalBody) {
                        patientHistoryModalBody.innerHTML = `<div class="alert alert-danger">Could not load patient history: ${error.message}</div>`;
                    }
                });
        });
    });

	function getStatusBadgeClass(status) {
	    if (!status) return 'bg-secondary';
	    const lowerStatus = status.toLowerCase();
	    switch (lowerStatus) {
	        case 'pending': return 'bg-warning text-dark';
	        case 'confirmed': return 'bg-primary';
	        case 'done': return 'bg-success';
	        case 'cancelled': return 'bg-danger';
	        case 'missed': return 'bg-secondary';
	        case 'no show': return 'bg-info text-dark';
	        default: return 'bg-secondary';
	    }
	}

	function renderPatientHistory(combinedHistoryData, modalBodyElement) {
	    if (!modalBodyElement) return;

	    // Data is already sorted by date descending from the backend for each list individually
	    const consultationAppointments = combinedHistoryData.consultationAppointments || [];
	    const serviceAppointments = combinedHistoryData.serviceAppointments || [];

	    if (consultationAppointments.length === 0 && serviceAppointments.length === 0) {
	        modalBodyElement.innerHTML = '<div class="text-center p-4"><i class="bi bi-info-circle fs-3 text-muted mb-2"></i><p class="text-muted">No appointment or service history found for this patient.</p></div>';
	        return;
	    }

	    let historyHtml = '<div class="patient-history-sections">';

	    // Section 1: Doctor Consultations
	    if (consultationAppointments.length > 0) {
	        historyHtml += `
	            <div class="history-section mb-4">
	                <h5 class="section-header p-3 bg-light border-bottom rounded-top">
	                    <i class="bi bi-clipboard2-pulse-fill text-primary me-2"></i>Doctor Consultations
	                </h5>
	                <div class="list-group list-group-flush rounded-bottom">`;
	        consultationAppointments.forEach(item => {
	            const formattedDate = item.appointmentDate ?
	                new Date(item.appointmentDate).toLocaleDateString('en-US', { year: 'numeric', month: 'long', day: 'numeric', hour: '2-digit', minute: '2-digit', hour12: true }) : 'N/A';
	            const statusText = item.status || 'N/A';
	            const statusBadgeClass = getStatusBadgeClass(statusText);
	            const findingsHtml = item.doctorFindings ?
	                `<div class="mt-2">
	                    <strong class="d-block mb-1 small text-muted">Findings:</strong>
	                    <div class="findings-preview-modal p-2 bg-light border rounded small">${item.doctorFindings.replace(/\n/g, '<br>')}</div>
	                </div>` :
	                '<div class="mt-1"><p class="text-muted small fst-italic mb-0"><i class="bi bi-info-circle"></i> No findings recorded.</p></div>';

	            historyHtml += `
	                <div class="list-group-item history-item-card p-3">
	                    <div class="d-flex w-100 justify-content-between align-items-center mb-2">
	                        <h6 class="mb-0 item-date"><i class="bi bi-calendar-event me-1"></i>${formattedDate}</h6>
	                        <span class="badge rounded-pill ${statusBadgeClass} py-2 px-3 ms-2">${statusText}</span>
	                    </div>
	                    <p class="mb-1"><small class="text-muted">Handled by:</small> <strong>${item.doctorName || 'N/A'}</strong></p>
	                    <p class="mb-1"><small class="text-muted">Reason:</small> ${item.reason || 'Not specified'}</p>
	                    ${findingsHtml}
	                </div>`;
	        });
	        historyHtml += `
	                </div>
	            </div>`; // End consultation history-section
	    }

	    // Section 2: Medical Services/Tests
	    if (serviceAppointments.length > 0) {
	        historyHtml += `
	            <div class="history-section mb-3">
	                <h5 class="section-header p-3 bg-light border-bottom rounded-top">
	                    <i class="bi bi-heart-pulse-fill text-info me-2"></i>Medical Services & Tests
	                </h5>
	                <div class="list-group list-group-flush rounded-bottom">`;
	        serviceAppointments.forEach(item => {
	            const formattedDate = item.appointmentDate ?
	                new Date(item.appointmentDate).toLocaleDateString('en-US', { year: 'numeric', month: 'long', day: 'numeric', hour: '2-digit', minute: '2-digit', hour12: true }) : 'N/A';
	            const statusText = item.status || 'N/A';
	            const statusBadgeClass = getStatusBadgeClass(statusText);
	            const serviceNamesDisplay = item.serviceNames || 'Not specified';
	            const resultSummarySnippetDisplay = item.resultSummarySnippet || '';
	            let resultLinkHtml = '';

	            if (item.hasDetailedResults && item.status && item.status.toLowerCase() === 'done') {
	                resultLinkHtml = `<a href="/doctor/service-appointment/${item.serviceAppointmentId}/result" class="btn btn-sm btn-outline-primary mt-2" target="_blank" title="View Full Report"><i class="bi bi-file-earmark-text"></i> View Full Report</a>`;
	            } else if (item.status && item.status.toLowerCase() === 'done' && !item.hasDetailedResults) {
	                resultLinkHtml = `<p class="text-muted small fst-italic mt-2 mb-0">(No detailed result notes found)</p>`;
	            } else if (item.status && (item.status.toLowerCase() === 'pending' || item.status.toLowerCase() === 'confirmed')) {
	                resultLinkHtml = `<p class="text-muted small fst-italic mt-2 mb-0">(Results pending submission)</p>`;
	            }

	            historyHtml += `
	                <div class="list-group-item history-item-card p-3">
	                    <div class="d-flex w-100 justify-content-between align-items-center mb-2">
	                        <h6 class="mb-0 item-date"><i class="bi bi-calendar-event me-1"></i>${formattedDate}</h6>
	                        <span class="badge rounded-pill ${statusBadgeClass} py-2 px-3 ms-2">${statusText}</span>
	                    </div>
	                    <p class="mb-1"><small class="text-muted">Performed by:</small> <strong>${item.staffName || 'N/A'}</strong></p>
	                    <p class="mb-1"><small class="text-muted">Service(s):</small> <strong>${serviceNamesDisplay}</strong></p>`;
	            if (resultSummarySnippetDisplay) {
	                historyHtml += `<div class="mt-1"><small class="text-muted fst-italic">Summary: ${resultSummarySnippetDisplay}</small></div>`;
	            }
	            if (resultLinkHtml) {
	                 historyHtml += `<div class="mt-2 text-md-end">${resultLinkHtml}</div>`;
	            }
	            historyHtml += `
	                </div>`;
	        });
	        historyHtml += `
	                </div>
	            </div>`; // End service history-section
	    }

	    historyHtml += '</div>'; // End patient-history-sections
	    modalBodyElement.innerHTML = historyHtml;
	}

    document.querySelectorAll('.modal.fade[id^="findingsReferralModal-"]').forEach(modalElement => {
        const referralTypeSelect = modalElement.querySelector('.referral-type-select');
        const appointmentId = referralTypeSelect.dataset.appointmentId;

        const allReferralFieldSections = modalElement.querySelectorAll('.referral-fields');
        const internalServiceFields = modalElement.querySelector(`#internalServiceFields-${appointmentId}`);
        const internalDoctorFields = modalElement.querySelector(`#internalDoctorFields-${appointmentId}`);
        const externalFields = modalElement.querySelector(`#externalFields-${appointmentId}`);
        const commonReferralFields = modalElement.querySelector(`#commonReferralFields-${appointmentId}`);
        
        const internalServiceCheckboxesContainer = internalServiceFields?.querySelector('.service-checkbox-container');
        const internalServiceCheckboxes = internalServiceFields?.querySelectorAll('.recommended-service-checkbox');
        const internalDoctorSelect = internalDoctorFields?.querySelector('.referred-internal-doctor-select');
        const externalDoctorNameInput = externalFields?.querySelector(`input[name="externalDoctorName"]`);
        const externalDoctorSpecInput = externalFields?.querySelector(`input[name="externalDoctorSpecialization"]`);
        const externalClinicNameInput = externalFields?.querySelector(`input[name="externalClinicName"]`);
        const reasonForReferralText = commonReferralFields?.querySelector('.reason-for-referral-text');

        function toggleReferralFields() {
            const selectedType = referralTypeSelect.value;

            allReferralFieldSections.forEach(section => {
                section.style.display = 'none';
                section.classList.remove('referral-fields-active');
            });
            
            // Reset required attributes on specific inputs
            if (internalServiceCheckboxes) internalServiceCheckboxes.forEach(cb => cb.required = false);
            if (internalDoctorSelect) internalDoctorSelect.required = false;
            if (externalDoctorNameInput) externalDoctorNameInput.required = false;
            if (externalDoctorSpecInput) externalDoctorSpecInput.required = false;
            if (externalClinicNameInput) externalClinicNameInput.required = false;
            if (reasonForReferralText) reasonForReferralText.required = false;
            
            const serviceErrorDiv = internalServiceFields?.querySelector('.service-selection-error');
            if (serviceErrorDiv) serviceErrorDiv.style.display = 'none';
            if (internalServiceCheckboxesContainer) internalServiceCheckboxesContainer.classList.remove('is-invalid');


            if (selectedType === "INTERNAL_TO_SERVICE") {
                internalServiceFields.style.display = 'block';
                internalServiceFields.classList.add('referral-fields-active');
                commonReferralFields.style.display = 'block';
                commonReferralFields.classList.add('referral-fields-active');
                if (reasonForReferralText) reasonForReferralText.required = true;
                // Service checkbox 'required' is handled by form submit validation
            } else if (selectedType === "INTERNAL_TO_DOCTOR") {
                internalDoctorFields.style.display = 'block';
                internalDoctorFields.classList.add('referral-fields-active');
                commonReferralFields.style.display = 'block';
                commonReferralFields.classList.add('referral-fields-active');
                if (internalDoctorSelect) internalDoctorSelect.required = true;
                if (reasonForReferralText) reasonForReferralText.required = true;
            } else if (selectedType === "EXTERNAL") {
                externalFields.style.display = 'block';
                externalFields.classList.add('referral-fields-active');
                commonReferralFields.style.display = 'block';
                commonReferralFields.classList.add('referral-fields-active');
                if (externalDoctorNameInput) externalDoctorNameInput.required = true;
                if (externalDoctorSpecInput) externalDoctorSpecInput.required = true;
                if (externalClinicNameInput) externalClinicNameInput.required = true;
                if (reasonForReferralText) reasonForReferralText.required = true;
            }
        }

        referralTypeSelect.addEventListener('change', toggleReferralFields);

        modalElement.addEventListener('show.bs.modal', function(event) {
            const button = event.relatedTarget;
            modalElement.querySelector('.patient-name-modal').textContent = button.dataset.patientName || 'N/A';
            modalElement.querySelector('.appointment-date-modal').textContent = button.dataset.appointmentDate || 'N/A';
            modalElement.querySelector('.appointment-reason-modal').textContent = button.dataset.appointmentReason || 'N/A';
            
            const findingsTextarea = modalElement.querySelector('.existing-findings-text');
            if (findingsTextarea) findingsTextarea.value = button.dataset.existingFindings || '';
            
            const summaryTextarea = commonReferralFields?.querySelector('.clinical-summary-referral-text');
            
            // Pre-fill logic
            if (findingsTextarea && summaryTextarea) {
                const currentFindings = findingsTextarea.value.trim();
                 // Always pre-fill, or clear if findings are empty
                summaryTextarea.value = currentFindings ? currentFindings : '';
            } else if (summaryTextarea) {
                summaryTextarea.value = ''; // Clear if no findings textarea
            }
            if (reasonForReferralText) reasonForReferralText.value = button.dataset.existingReferralNotes || '';

            referralTypeSelect.value = ""; 
            toggleReferralFields();
            
            modalElement.querySelector('form.needs-validation').classList.remove('was-validated');
            modalElement.querySelectorAll('.is-invalid').forEach(el => el.classList.remove('is-invalid'));
            internalServiceCheckboxesContainer?.classList.remove('is-invalid');

        });

        const form = modalElement.querySelector('form.needs-validation');
        form.addEventListener('submit', function(event) {
            const selectedType = referralTypeSelect.value;
            let isFormValid = form.checkValidity();

            if (selectedType === "INTERNAL_TO_SERVICE") {
                const anyServiceChecked = internalServiceCheckboxes ? Array.from(internalServiceCheckboxes).some(cb => cb.checked) : false;
                const serviceErrorDiv = internalServiceFields?.querySelector('.service-selection-error');
                if (!anyServiceChecked) {
                    if (serviceErrorDiv) serviceErrorDiv.style.display = 'block';
                    if (internalServiceCheckboxesContainer) internalServiceCheckboxesContainer.classList.add('is-invalid');
                    isFormValid = false;
                } else {
                    if (serviceErrorDiv) serviceErrorDiv.style.display = 'none';
                    if (internalServiceCheckboxesContainer) internalServiceCheckboxesContainer.classList.remove('is-invalid');
                }
            }
            
            if (!isFormValid) {
                event.preventDefault();
                event.stopPropagation();
            }
            form.classList.add('was-validated');
        });
    });

    // Email Referral Letter Logic (using event delegation for future-proof buttons if rows are dynamic)
    document.body.addEventListener('click', function(event) {
        if (event.target.matches('.email-referral-letter-btn') || event.target.closest('.email-referral-letter-btn')) {
            const button = event.target.closest('.email-referral-letter-btn');
            const referralId = button.dataset.referralId;
            const patientEmail = button.dataset.patientEmail;
            const patientName = button.dataset.patientName;

            const recipientEmail = prompt(`Enter email to send referral letter for ${patientName}:`, patientEmail || '');

            if (recipientEmail && referralId) {
                const emailForm = document.createElement('form');
                emailForm.method = 'POST';
                emailForm.action = `/doctor/referral/${referralId}/letter/email`;
                emailForm.style.display = 'none';

                const csrfTokenInput = document.querySelector('meta[name="_csrf"]');
                const csrfHeaderInput = document.querySelector('meta[name="_csrf_parameter"]');

                if (csrfTokenInput && csrfHeaderInput) {
                    const csrfInput = document.createElement('input');
                    csrfInput.type = 'hidden';
                    csrfInput.name = csrfHeaderInput.getAttribute('content');
                    csrfInput.value = csrfTokenInput.getAttribute('content');
                    emailForm.appendChild(csrfInput);
                } else {
                    console.warn('CSRF meta tags not found. Submission might fail.');
                }

                const emailField = document.createElement('input');
                emailField.type = 'hidden';
                emailField.name = 'recipientEmail';
                emailField.value = recipientEmail;
                emailForm.appendChild(emailField);

                document.body.appendChild(emailForm);
                
                const originalButtonText = button.innerHTML;
                button.innerHTML = '<span class="spinner-border spinner-border-sm" role="status" aria-hidden="true"></span> Sending...';
                button.disabled = true;
                
                emailForm.submit();
                // Note: Re-enabling the button or changing text back would typically be handled 
                // by the page reload and Thymeleaf re-rendering based on flash attributes.
            }
        }
    });

}); // End of DOMContentLoaded
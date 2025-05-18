// File: Appointement-system/src/main/resources/static/js/doctor-dashboard.js

document.addEventListener('DOMContentLoaded', function() {
    // Preserve filter selections when page reloads
    const urlParams = new URLSearchParams(window.location.search);
    const filterStatusEl = document.getElementById('filterStatus');
    const filterPeriodEl = document.getElementById('filterPeriod');
    const sortOrderEl = document.getElementById('sortOrder');
    const searchTermEl = document.getElementById('searchTerm'); // For doctor's own appointments search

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

    // Client-side search for doctor's own appointments (submits form on Enter)
    if (searchTermEl) {
        searchTermEl.addEventListener('keyup', function(event) {
            if (event.key === 'Enter') {
                document.getElementById('filterForm').submit();
            }
        });
    }

    // --- Action Buttons (Confirm, Done, No Show) ---
    document.querySelectorAll('.action-button').forEach(button => {
        button.addEventListener('click', function(event) {
            event.preventDefault(); // Prevent default button behavior

            const formaction = this.dataset.formaction;
            const appointmentId = this.dataset.appointmentId;
            const confirmMessage = this.dataset.confirmMessage;

            if (!formaction || !appointmentId) {
                console.error('Button is missing data-formaction or data-appointment-id attribute.');
                return;
            }

            if (confirmMessage && !confirm(confirmMessage)) {
                return; // User cancelled the action
            }

            const form = document.getElementById('actionForm-' + appointmentId);
            if (form) {
                form.action = formaction;
                form.submit();
            } else {
                console.error('Action form not found for ID:', appointmentId);
                // Optionally, display an error to the user
                alert('An error occurred. Could not find the action form.');
            }
        });
    });

    // --- Patient History Modal Logic ---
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
                         // Try to get error message from response body if JSON, otherwise use statusText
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
	
    // Helper function to get status badge CSS class
    function getStatusBadgeClass(status) {
        if (!status) return 'bg-secondary'; // Default for unknown status
        const lowerStatus = status.toLowerCase();
        switch (lowerStatus) {
            case 'pending':
                return 'bg-warning text-dark';
            case 'confirmed':
                return 'bg-primary';
            case 'done':
                return 'bg-success';
            case 'cancelled':
                return 'bg-danger';
            case 'missed':
                return 'bg-secondary'; 
            case 'no show': // Make sure this matches the exact string used for "No Show" status
                return 'bg-info text-dark'; 
            default:
                return 'bg-secondary';
        }
    }

	function renderPatientHistory(combinedHistoryData, modalBodyElement) {
	        if (!modalBodyElement) return;

	        if (!combinedHistoryData || 
	            ((!combinedHistoryData.consultationAppointments || combinedHistoryData.consultationAppointments.length === 0) &&
	             (!combinedHistoryData.serviceAppointments || combinedHistoryData.serviceAppointments.length === 0))) {
	            modalBodyElement.innerHTML = '<p class="text-center text-muted">No appointment or service history found for this patient.</p>';
	            return;
	        }

	        let historyHtml = '<ul class="list-group list-group-flush">';

	        // Render Consultation Appointments
	        if (combinedHistoryData.consultationAppointments && combinedHistoryData.consultationAppointments.length > 0) {
	            historyHtml += '<li class="list-group-item"><h6 class="mb-0 text-primary"><i class="bi bi-clipboard2-pulse-fill me-2"></i>Doctor Consultations</h6></li>';
	            combinedHistoryData.consultationAppointments.forEach(appt => {
	                const formattedDate = appt.appointmentDate ?
	                    new Date(appt.appointmentDate).toLocaleDateString('en-CA', {
	                        year: 'numeric', month: 'short', day: 'numeric',
	                        hour: '2-digit', minute: '2-digit', hour12: true
	                    }) : 'N/A';
	                const statusText = appt.status || 'N/A';
	                const statusBadgeClass = getStatusBadgeClass(statusText); // Ensure this function exists
	                const findingsHtml = appt.doctorFindings ?
	                    `<div class="mt-2">
	                        <strong>Findings:</strong>
	                        <div class="findings-preview-modal">${appt.doctorFindings.replace(/\n/g, '<br>')}</div>
	                     </div>` :
	                    '<p class="text-muted small mt-1"><i class="bi bi-info-circle"></i> No findings recorded.</p>';

	                historyHtml += `
	                    <li class="list-group-item history-item">
	                        <div class="d-flex w-100 justify-content-between">
	                            <h6 class="mb-1">
	                                <i class="bi bi-calendar-event me-2"></i>${formattedDate}
	                                <span class="ms-2 badge rounded-pill ${statusBadgeClass}">${statusText}</span> 
	                            </h6>
	                            <small class="text-muted">Handled by: ${appt.doctorName || 'N/A'}</small>
	                        </div>
	                        <p class="mb-1"><strong>Reason:</strong> ${appt.reason || 'Not specified'}</p>
	                        ${findingsHtml}
	                    </li>`;
	            });
	        }

	        // Render Service Appointments
	        if (combinedHistoryData.serviceAppointments && combinedHistoryData.serviceAppointments.length > 0) {
	            historyHtml += '<li class="list-group-item mt-3"><h6 class="mb-0 text-info"><i class="bi bi-heart-pulse-fill me-2"></i>Medical Services/Tests</h6></li>';
	            combinedHistoryData.serviceAppointments.forEach(sa => {
	                const formattedDate = sa.appointmentDate ?
	                    new Date(sa.appointmentDate).toLocaleDateString('en-CA', {
	                        year: 'numeric', month: 'short', day: 'numeric',
	                        hour: '2-digit', minute: '2-digit', hour12: true
	                    }) : 'N/A';
	                const statusText = sa.status || 'N/A';
	                const statusBadgeClass = getStatusBadgeClass(statusText);
	                let resultLinkHtml = '';
					if (sa.hasDetailedResults && sa.status && sa.status.toLowerCase() === 'done') {
					                    resultLinkHtml = `<a href="/doctor/service-appointment/${sa.serviceAppointmentId}/result" 
					                                          class="btn btn-sm btn-outline-primary float-end mt-1" 
					                                          target="_blank" title="View Full Report">
					                                          <i class="bi bi-file-earmark-text"></i> View Report
					                                       </a>`;
					                } else if (sa.status && sa.status.toLowerCase() === 'done' && !sa.hasDetailedResults) {
					                     resultLinkHtml = `<span class="text-muted float-end small mt-1">(No detailed notes found)</span>`;
					                } else if (sa.status && (sa.status.toLowerCase() === 'pending' || sa.status.toLowerCase() === 'confirmed')) {
					                    resultLinkHtml = `<span class="text-muted float-end small mt-1">(Results pending)</span>`;
					                }


					                historyHtml += `
					                    <li class="list-group-item history-item">
					                        <div class="d-flex w-100 justify-content-between">
					                            <h6 class="mb-1">
					                                <i class="bi bi-calendar-event me-2"></i>${formattedDate}
					                                <span class="ms-2 badge rounded-pill ${statusBadgeClass}">${statusText}</span>
					                            </h6>
					                             <small class="text-muted">Performed by: ${sa.staffName || 'N/A'}</small>
					                        </div>
					                        <div class="d-flex justify-content-between align-items-start">
					                            <p class="mb-1 flex-grow-1"><strong>Service(s):</strong> ${sa.serviceNames || 'Not specified'}<br>
					                                <small class="text-muted fst-italic" th:if="${sa.resultSummarySnippet}" th:text="${sa.resultSummarySnippet}"></small>
					                            </p>
					                            ${resultLinkHtml}
					                        </div>
					                    </li>`;
					            });
	        }
	        historyHtml += '</ul>';
	        modalBodyElement.innerHTML = historyHtml;
	    }

});
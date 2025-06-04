document.addEventListener('DOMContentLoaded', function() {

	// --- Global Variables & Helper Functions ---
	let chartInstances = {}; // To store chart objects for potential destruction/update
	let analyticsLoaded = false; // Flag for overview tab
	let appointmentsInitialized = false; // Flag for appointments tab
	let servicesInitialized = false; // Flag for booked services tab

	// Function to destroy a chart if it exists
	function destroyChart(chartId) {
		if (chartInstances[chartId]) {
			chartInstances[chartId].destroy();
			delete chartInstances[chartId];
			console.log(`Chart ${chartId} destroyed.`);
		}
	}

	// Helper function to format date (customize as needed)
	function formatDate(dateString) {
		if (!dateString) return '-';
		try {
			// Using a more common format, adjust locale and options as needed
			const options = { year: 'numeric', month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit', hour12: false };
			return new Intl.DateTimeFormat('en-GB', options).format(new Date(dateString)); // Example: en-GB for dd/mm/yyyy HH:MM
		} catch (e) {
			console.error("Error formatting date:", dateString, e);
			return dateString; // Return original if formatting fails
		}
	}

	// Helper to update Stat Card text
	function updateStatCard(elementId, value) {
		const element = document.getElementById(elementId);
		if (element) {
			element.textContent = value;
		} else {
			// It's okay if some optional stat cards aren't in the HTML
			// console.warn(`Stat card element not found: ${elementId}`);
		}
	}

	// --- Analytics / Overview Tab Specific Logic ---
	const overviewTabPane = document.getElementById('overview');
	const overviewTabEl = document.getElementById('overview-tab');

	async function loadAnalyticsData() {
		console.log("Fetching and rendering analytics data...");
		analyticsLoaded = false; // Reset flag to allow refresh if tab is revisited

		updateStatCard('pending-count', '...');
		updateStatCard('completion-rate-value', '...');

		try {
			const [statusData, dailyData, workloadData, popularityData] = await Promise.all([
				fetch('admin/api/appointment-status').then(handleFetchResponse),
				fetch('admin/api/appointments-per-day').then(handleFetchResponse),
				fetch('admin/api/doctor-workload').then(handleFetchResponse),
				fetch('admin/api/service-popularity').then(handleFetchResponse)
			]);

			updateStatCards(statusData);
			renderAppointmentStatusChart(statusData);
			renderAppointmentsPerDayChart(dailyData);
			renderDoctorWorkloadChart(workloadData);
			renderServicePopularityChart(popularityData);

			analyticsLoaded = true;

		} catch (error) {
			console.error('Error loading analytics data:', error);
			const errorContainer = document.getElementById('overview').querySelector('.card-body');
			if (errorContainer) {
			    const existingError = errorContainer.querySelector('.alert.alert-danger');
			    if (existingError) {
			        existingError.innerHTML = `Failed to load analytics data: HTTP error! status: ${error.status || 'unknown'}, message: ${error.message || 'Network error or server is unreachable.'} <br/> Ensure the API endpoints like 'admin/api/service-popularity' are correct and the application is running.`;
			    } else {
                    const errorDiv = document.createElement('div');
                    errorDiv.className = 'alert alert-danger';
                    errorDiv.setAttribute('role', 'alert');
                    errorDiv.innerHTML = `Failed to load analytics data: HTTP error! status: ${error.status || 'unknown'}, message: ${error.message || 'Network error or server is unreachable.'} <br/> Ensure the API endpoints like 'admin/api/service-popularity' are correct and the application is running.`;
                    const chartRow = errorContainer.querySelector('.row.g-3.mb-4'); 
                    if (chartRow) {
                        chartRow.parentNode.insertBefore(errorDiv, chartRow);
                    } else {
                        errorContainer.prepend(errorDiv);
                    }
                }
			}
		}
	}

	function updateStatCards(statusData) {
		try {
			const dataMap = new Map();
			if (statusData && statusData.labels && statusData.data) {
				statusData.labels.forEach((label, index) => {
					dataMap.set(label, statusData.data[index] || 0);
				});
			}

			const pendingCount = dataMap.get('Pending') || 0;
			const doneCount = dataMap.get('Done') || 0;
			const missedCount = dataMap.get('Missed') || 0;
			const noShowCount = dataMap.get('No Show') || 0;
			const cancelledCount = dataMap.get('Cancelled') || 0;


			const totalAppointmentsForRate = doneCount + cancelledCount + missedCount + noShowCount;


			updateStatCard('pending-count', pendingCount);
			updateStatCard('missed-appointments-count', missedCount);
			updateStatCard('no-show-appointments-count', noShowCount);

			let rateText = 'N/A';
			if (totalAppointmentsForRate > 0) {
				const rate = ((doneCount / totalAppointmentsForRate) * 100);
				rateText = isNaN(rate) ? 'N/A' : `${rate.toFixed(1)}%`;
			} else if (doneCount > 0 && totalAppointmentsForRate === 0) { 
				rateText = '100.0%';
			}


			updateStatCard('completion-rate-value', rateText);

		} catch (e) {
			console.error("Error updating stat cards", e);
			updateStatCard('pending-count', 'Error');
			updateStatCard('completion-rate-value', 'Error');
			updateStatCard('missed-appointments-count', 'Error');
			updateStatCard('no-show-appointments-count', 'Error');
		}
	}

	function renderAppointmentStatusChart(chartData) {
		const ctx = document.getElementById('appointmentStatusChart')?.getContext('2d');
		if (!ctx || !chartData?.labels || !chartData?.data) {
			console.warn("Missing data or context for Appointment Status Chart");
			const chartContainer = document.getElementById('appointmentStatusChart');
			if (chartContainer) chartContainer.innerHTML = '<p class="text-muted text-center">Chart data unavailable.</p>';
			return;
		}
		destroyChart('appointmentStatusChart');

		const statusColors = {
			'Pending': 'rgb(255, 193, 7)',
			'Confirmed': 'rgb(13, 110, 253)',
			'Done': 'rgb(25, 135, 84)',
			'Cancelled': 'rgb(220, 53, 69)',
			'Missed': 'rgb(108, 117, 125)',
			'No Show': 'rgb(255, 159, 64)'
		};

		const backgroundColors = chartData.labels.map(label => statusColors[label] || '#cccccc');

		chartInstances['appointmentStatusChart'] = new Chart(ctx, {
			type: 'doughnut',
			data: {
				labels: chartData.labels,
				datasets: [{
					label: 'Appointment Status',
					data: chartData.data,
					backgroundColor: backgroundColors,
					borderColor: '#fff',
					borderWidth: 2,
					hoverOffset: 4
				}]
			},
			options: {
				responsive: true,
				maintainAspectRatio: false,
				plugins: {
					legend: {
						position: 'bottom',
						labels: {
							padding: 15,
							boxWidth: 12,
							font: { size: 10 }
						}
					},
					tooltip: {
						callbacks: {
							label: function(context) {
								let label = context.label || '';
								if (label) {
									label += ': ';
								}
								if (context.parsed !== null) {
									label += context.parsed;
								}
								const total = context.dataset.data.reduce((sum, current) => sum + current, 0);
								if (total > 0) {
									const percentage = (context.parsed / total * 100).toFixed(1) + '%';
									label += ` (${percentage})`;
								}
								return label;
							}
						}
					}
				}
			}
		});
	}

	function renderAppointmentsPerDayChart(chartData) {
		const ctx = document.getElementById('appointmentsPerDayChart')?.getContext('2d');
		if (!ctx || !chartData?.labels || !chartData?.data) {
			console.warn("Missing data or context for Appointments Per Day Chart");
			return;
		}
		destroyChart('appointmentsPerDayChart');
		const dayOrder = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"]; 
		const sortedLabels = []; const sortedData = []; const dataMap = new Map(chartData.labels.map((label, i) => [label, chartData.data[i]]));
		dayOrder.forEach(day => { sortedLabels.push(day); sortedData.push(dataMap.get(day) || 0); });
		chartInstances['appointmentsPerDayChart'] = new Chart(ctx, { 
			type: 'line',
			data: { labels: sortedLabels, datasets: [{ label: 'Appointments', data: sortedData, fill: false, borderColor: 'rgb(75, 192, 192)', tension: 0.1 }] },
			options: { responsive: true, scales: { y: { beginAtZero: true, ticks: { stepSize: 1 } } }, plugins: { legend: { display: false } } }
		});
	}

	function renderDoctorWorkloadChart(chartData) {
		const ctx = document.getElementById('doctorWorkloadChart')?.getContext('2d');
		if (!ctx || !chartData?.labels || !chartData?.data) {
			console.warn("Missing data or context for Doctor Workload Chart");
			return;
		}
		destroyChart('doctorWorkloadChart');
		chartInstances['doctorWorkloadChart'] = new Chart(ctx, { 
			type: 'bar',
			data: { labels: chartData.labels, datasets: [{ label: 'Appointments', data: chartData.data, backgroundColor: 'rgba(54, 162, 235, 0.6)', borderColor: 'rgba(54, 162, 235, 1)', borderWidth: 1 }] },
			options: { indexAxis: 'y', responsive: true, scales: { x: { beginAtZero: true, ticks: { stepSize: 1 } } }, plugins: { legend: { display: false } } }
		});
	}

	function renderServicePopularityChart(chartData) {
		const ctx = document.getElementById('servicePopularityChart')?.getContext('2d');
		if (!ctx || !chartData?.labels || !chartData?.data) {
			console.warn("Missing data or context for Service Popularity Chart");
			return;
		}
		destroyChart('servicePopularityChart');
		chartInstances['servicePopularityChart'] = new Chart(ctx, { 
			type: 'bar',
			data: { labels: chartData.labels, datasets: [{ label: 'Bookings', data: chartData.data, backgroundColor: 'rgba(255, 159, 64, 0.6)', borderColor: 'rgba(255, 159, 64, 1)', borderWidth: 1 }] },
			options: { responsive: true, scales: { y: { beginAtZero: true, ticks: { stepSize: 1 } } }, plugins: { legend: { display: false } } }
		});
	}

	const appointmentsTabPane = document.getElementById('appointments');
	const appointmentsTabEl = document.getElementById('appointments-tab');
	const appointmentFilterForm = document.getElementById('appointment-filter-form');
	const appointmentsTableBody = document.getElementById('appointments-table-body');
	const resetApptFiltersBtn = appointmentsTabPane?.querySelector('#reset-filters-btn'); 
	const quickFilterContainer = document.getElementById('appointment-quick-filters'); 

	const filterStartDateInput = document.getElementById('filter-start-date');
	const filterEndDateInput = document.getElementById('filter-end-date');
	const filterDateErrorDiv = document.createElement('div'); 
	filterDateErrorDiv.className = 'text-danger small mt-1';
	filterDateErrorDiv.style.display = 'none';

	function getDateRange(period) {
		const today = new Date();
		today.setHours(0, 0, 0, 0); 
		const tomorrow = new Date(today);
		tomorrow.setDate(today.getDate() + 1);
		tomorrow.setMilliseconds(tomorrow.getMilliseconds() - 1); 

		const formatISO = (date) => date.toISOString().split('T')[0]; 

		if (period === 'today') {
			return { startDate: formatISO(today), endDate: formatISO(today) };
		} else if (period === 'week') {
			const dayOfWeek = today.getDay(); 
			const diff = today.getDate() - dayOfWeek + (dayOfWeek === 0 ? -6 : 1); 
			const startOfWeek = new Date(today.setDate(diff));
			const endOfWeek = new Date(startOfWeek);
			endOfWeek.setDate(startOfWeek.getDate() + 6); 
			endOfWeek.setHours(23, 59, 59, 999); 

			return { startDate: formatISO(startOfWeek), endDate: formatISO(endOfWeek) };
		}
		return {}; 
	}

	if (quickFilterContainer) {
		quickFilterContainer.addEventListener('click', function(event) {
			if (event.target.tagName === 'BUTTON') {
				quickFilterContainer.querySelectorAll('.nav-link').forEach(btn => btn.classList.remove('active'));
				event.target.classList.add('active');

				const filterType = event.target.dataset.filterType;
				const filterValue = event.target.dataset.value;
				let params = {};

				if (filterType === 'all') {
				} else if (filterType === 'status') {
					params.status = filterValue;
				} else if (filterType === 'period') {
					const dates = getDateRange(filterValue);
					params.startDate = dates.startDate;
					params.endDate = dates.endDate;
				}
				if (appointmentFilterForm) {
					appointmentFilterForm.reset();
				}
				fetchAndRenderAppointments(params);
			}
		});
	}

	function initializeAppointmentFilters() {
		console.log("Initializing appointment filters...");
		if (filterEndDateInput && filterEndDateInput.parentElement) {
			filterEndDateInput.parentElement.appendChild(filterDateErrorDiv);
		}

		function validateDateRange() {
			if (filterStartDateInput && filterEndDateInput && filterDateErrorDiv) {
				const startDate = filterStartDateInput.value;
				const endDate = filterEndDateInput.value;

				filterDateErrorDiv.style.display = 'none'; 
				filterDateErrorDiv.textContent = '';
				filterStartDateInput.classList.remove('is-invalid');
				filterEndDateInput.classList.remove('is-invalid');

				if (startDate && endDate && endDate < startDate) {
					filterDateErrorDiv.textContent = 'End date cannot be earlier than start date.';
					filterDateErrorDiv.style.display = 'block';
					filterStartDateInput.classList.add('is-invalid');
					filterEndDateInput.classList.add('is-invalid');
					return false; 
				}
			}
			return true; 
		}
		filterStartDateInput?.addEventListener('change', validateDateRange);
		filterEndDateInput?.addEventListener('change', validateDateRange);
	}

	async function fetchAndRenderAppointments(params = {}) {
		const query = new URLSearchParams(params).toString();
		console.log(`Fetching appointments with params: ${query}`);
		if (!appointmentsTableBody) return; 
		appointmentsTableBody.innerHTML = `<tr><td colspan="7" class="text-center text-muted">Loading...</td></tr>`; 

		try {
			const response = await fetch(`admin/api/appointments/filter?${query}`); 
			const appointments = await handleFetchResponse(response); 
			renderAppointmentTable(appointments);
		} catch (error) {
			console.error('Error fetching appointments:', error);
			appointmentsTableBody.innerHTML = `<tr><td colspan="7" class="text-center text-danger">Error loading appointments: ${error.message}</td></tr>`;
		}
	}

	function renderAppointmentTable(appointments) {
		if (!appointmentsTableBody) return;
		appointmentsTableBody.innerHTML = ''; 

		if (!Array.isArray(appointments) || appointments.length === 0) {
			appointmentsTableBody.innerHTML = '<tr><td colspan="7" class="text-center text-muted">No appointments found matching criteria.</td></tr>';
			return;
		}

		const now = new Date();
		const todayNormalized = new Date(); // For comparing dates only
		todayNormalized.setHours(0,0,0,0);

		const csrfToken = document.querySelector('input[name="_csrf"]')?.value || document.querySelector('meta[name="_csrf"]')?.content;
		const csrfParamName = document.querySelector('input[name="_csrf"]')?.name || document.querySelector('meta[name="_csrf_parameter"]')?.content || '_csrf';

		appointments.forEach(appointment => {
			const appointmentDateObj = new Date(appointment.appointmentDate);
			const appointmentDateNormalized = new Date(appointmentDateObj); // For comparing dates only
			appointmentDateNormalized.setHours(0,0,0,0);

			const isPast = appointmentDateObj < now; // True if appointment time has passed
			const isTodayOrPast = appointmentDateNormalized <= todayNormalized; // True if appointment date is today or in the past

			const status = appointment.status || 'Unknown';
			const finalStatuses = ['Done', 'Cancelled', 'Rejected']; 

			const appointmentDate = formatDate(appointment.appointmentDate);
			const createdAtDate = formatDate(appointment.createdAt);

			let statusClass = 'bg-dark';
			const lowerStatus = status.toLowerCase();
			if (lowerStatus === 'pending') statusClass = 'bg-warning text-dark';
			else if (lowerStatus === 'confirmed') statusClass = 'bg-primary';
			else if (lowerStatus === 'done') statusClass = 'bg-success';
			else if (lowerStatus === 'cancelled') statusClass = 'bg-danger';
			else if (lowerStatus === 'rejected') statusClass = 'bg-secondary';
			else if (lowerStatus === 'missed') statusClass = 'bg-secondary text-muted';
			else if (lowerStatus === 'no show') statusClass = 'bg-info text-dark';

			let actionsHtml = '<div class="btn-group btn-group-sm" role="group">';
			if (!finalStatuses.includes(status)) {
				if (status === 'Pending' && !isPast) {
					actionsHtml += `<form method="POST" action="admin/confirm/${appointment.appointmentId}" style="display:inline; margin-right: 2px;">`; 
					actionsHtml += `<input type="hidden" name="${csrfParamName}" value="${csrfToken}"/>`;
					actionsHtml += `<button type="submit" class="btn btn-outline-success btn-sm" title="Confirm"><i class="bi bi-check-lg me-1"></i>Confirm</button></form>`;
				}
				// Corrected condition for "Mark Done" button
				if (status === 'Confirmed' && isTodayOrPast) { 
				    actionsHtml += `<form method="POST" action="admin/done/${appointment.appointmentId}" style="display:inline; margin-right: 2px;">`; 
				    actionsHtml += `<input type="hidden" name="${csrfParamName}" value="${csrfToken}"/>`;
				    actionsHtml += `<button type="submit" class="btn btn-outline-primary btn-sm" title="Mark Done"><i class="bi bi-check-circle-fill me-1"></i>Done</button></form>`;
				}
				if (status === 'Confirmed' && isPast) { // isPast checks if the exact time has passed
					actionsHtml += `<form method="POST" action="admin/appointments/no-show/${appointment.appointmentId}" style="display:inline; margin-left: 2px;">`; 
					actionsHtml += `<input type="hidden" name="${csrfParamName}" value="${csrfToken}"/>`;
					actionsHtml += `<button type="submit" class="btn btn-outline-info btn-sm" title="Mark No Show" onclick="return confirm('Mark this appointment as No Show?');"><i class="bi bi-person-x-fill me-1"></i>No Show</button></form>`;
				}
				if ((status === 'Pending' || status === 'Confirmed') && !isPast) {
					actionsHtml += `<form method="POST" action="admin/cancel/${appointment.appointmentId}" style="display:inline; margin-left: 2px;">`; 
					actionsHtml += `<input type="hidden" name="${csrfParamName}" value="${csrfToken}"/>`;
					actionsHtml += `<button type="submit" class="btn btn-outline-danger btn-sm" title="Cancel" onclick="return confirm('Cancel this appointment?');"><i class="bi bi-x-lg me-1"></i>Cancel</button></form>`;
				}
				if (status === 'Missed' || status === 'No Show') {
					actionsHtml += `<button type="button" class="btn btn-outline-warning btn-sm reconfirm-missed-btn" 
	                                         data-bs-toggle="modal" data-bs-target="#reconfirmAppointmentModal"
	                                         data-appointment-id="${appointment.appointmentId}"
	                                         data-patient-name="${appointment.patientName || 'N/A'}"
	                                         data-original-date="${appointment.appointmentDate}"
	                                         data-original-reason="${appointment.reason || ''}"
	                                         title="Reschedule & Reconfirm">
	                                    <i class="bi bi-calendar2-event me-1"></i> Reconfirm
	                                 </button>`;
				}
				if (isPast && status === 'Pending') {
					actionsHtml += `<small class="text-muted ms-2">(Past)</small>`;
				}
			} else {
				actionsHtml += `<small class="text-muted ms-2">(${status})</small>`;
			}
			actionsHtml += '</div>';

			let rowClass = '';
			if (finalStatuses.includes(status)) {
				rowClass = 'class="table-light text-muted opacity-75"';
			} else if (isPast && (status === 'Pending' || status === 'Confirmed')) { 
				rowClass = 'class="table-secondary text-muted"';
			}

			const patientName = appointment.patientName || 'N/A';
			const doctorName = appointment.doctorName || 'N/A';
			const formattedApptDate = appointmentDate || 'N/A';
			const formattedCreatedAt = createdAtDate || '-';

			const row = `
	            <tr ${rowClass}>
	                <td>${appointment.appointmentId || 'N/A'}</td>
	                <td>${patientName}</td>
	                <td>${doctorName}</td>
	                <td>${formattedApptDate}</td>
	                <td><span class="badge rounded-pill ${statusClass}">${status}</span></td>
	                <td>${formattedCreatedAt}</td>
	                <td>${actionsHtml}</td>
	            </tr>`;
			appointmentsTableBody.insertAdjacentHTML('beforeend', row);
		});
	}

	const appointmentsTableBodyForDelegation = document.getElementById('appointments-table-body');
	if (appointmentsTableBodyForDelegation) {
		appointmentsTableBodyForDelegation.addEventListener('click', function(event) {
			const button = event.target.closest('.reconfirm-missed-btn');
			if (button) {
				const appointmentId = button.dataset.appointmentId;
				const patientName = button.dataset.patientName;
				const originalReason = button.dataset.originalReason;

				const modalForm = document.getElementById('reconfirmAppointmentForm');
				const modalLabel = document.getElementById('reconfirmAppointmentModalLabel');
				const patientNameSpan = document.getElementById('reconfirmPatientName');
				const appointmentIdInput = document.getElementById('reconfirmAppointmentId'); 
				const newReasonInput = document.getElementById('newReason');
				const newDateInput = document.getElementById('newAppointmentDate');

				if (!appointmentId || appointmentId === "undefined") { 
					console.error("Error: Reconfirm button clicked, but appointmentId is missing or undefined. Button's dataset:", button.dataset);
					if (modalForm) { 
						modalForm.onsubmit = function(submitEvent) {
							submitEvent.preventDefault();
							alert("Cannot reconfirm: Appointment ID is missing. Please refresh and try again.");
							var reconfirmModalInstance = bootstrap.Modal.getInstance(document.getElementById('reconfirmAppointmentModal'));
							if (reconfirmModalInstance) {
								reconfirmModalInstance.hide();
							}
							return false;
						};
					}
					return; 
				} else {
					if (modalForm) modalForm.onsubmit = null; 
				}

				if (modalForm) {
					modalForm.action = `admin/appointments/${appointmentId}/reconfirm`; // Relative path
				}
				if (modalLabel) {
					modalLabel.textContent = `Reconfirm Appointment ID: ${appointmentId}`;
				}
				if (patientNameSpan) {
					patientNameSpan.textContent = patientName;
				}
				if (appointmentIdInput) { 
					appointmentIdInput.value = appointmentId;
				}
				if (newReasonInput) {
					newReasonInput.value = originalReason;
				}

				const now = new Date();
				const offset = now.getTimezoneOffset() * 60000; 
				const localISOTime = (new Date(now - offset)).toISOString().slice(0, 16);
				if (newDateInput) {
					newDateInput.min = localISOTime;
					newDateInput.value = ''; 
				}
			}
		});
	}

	const bookedServicesTabPane = document.getElementById('booked-services');
	const bookedServicesTabEl = document.getElementById('booked-services-tab');
	const serviceFilterPills = document.getElementById('service-filter-pills');
	const serviceStatusFilterPills = document.getElementById('service-status-filter-pills');
	const serviceSortGroup = document.getElementById('service-sort-group');
	const bookedServicesTableBody = document.getElementById('booked-services-table-body');

	let currentServiceFilters = { serviceId: '', status: '', sort: 'newest' };

	function initializeBookedServicesFilters() {
		console.log("Setting up booked services filters...");
		serviceFilterPills?.querySelector('button[data-service-id=""]')?.classList.add('active');
		serviceStatusFilterPills?.querySelector('button[data-status=""]')?.classList.add('active');
		serviceSortGroup?.querySelector('button[data-sort="newest"]')?.classList.add('active');
	}

	async function fetchAndRenderBookedServices(params = {}) {
		const query = new URLSearchParams(params).toString();
		console.log(`Fetching booked services with params: ${query}`);
		if (!bookedServicesTableBody) return;
		bookedServicesTableBody.innerHTML = `<tr><td colspan="6" class="text-center text-muted">Loading...</td></tr>`;

		try {
			const response = await fetch(`admin/api/service-appointments/filter?${query}`); 
			const serviceAppointments = await handleFetchResponse(response); 
			renderBookedServicesTable(serviceAppointments);
		} catch (error) {
			console.error('Error fetching booked services:', error);
			bookedServicesTableBody.innerHTML = `<tr><td colspan="6" class="text-center text-danger">Error loading booked services: ${error.message}</td></tr>`;
		}
	}

	function renderBookedServicesTable(serviceAppointments) {
		if (!bookedServicesTableBody) return;
		bookedServicesTableBody.innerHTML = ''; 

		if (!Array.isArray(serviceAppointments) || serviceAppointments.length === 0) {
			bookedServicesTableBody.innerHTML = '<tr><td colspan="6" class="text-center text-muted">No booked services found matching criteria.</td></tr>'; 
			return;
		}

		const now = new Date(); 
		const csrfToken = document.querySelector('input[name="_csrf"]')?.value;
		const csrfParamName = document.querySelector('input[name="_csrf"]')?.name || '_csrf';

		serviceAppointments.forEach(sa => {
			const appointmentDateObj = new Date(sa.appointmentDate);
			const isPast = appointmentDateObj < now; 
			const status = sa.status || 'Unknown';
			const finalStatuses = ['Done', 'Cancelled', 'Rejected', 'Missed', 'No Show']; 

			const appointmentDate = formatDate(sa.appointmentDate);
			let statusClass = 'bg-dark'; 
			const lowerStatus = status.toLowerCase();
			if (lowerStatus === 'pending') statusClass = 'bg-warning text-dark';
			else if (lowerStatus === 'confirmed') statusClass = 'bg-primary';
			else if (lowerStatus === 'done') statusClass = 'bg-success';
			else if (lowerStatus === 'cancelled') statusClass = 'bg-danger';
			else if (lowerStatus === 'rejected') statusClass = 'bg-secondary'; 
			else if (lowerStatus === 'missed') statusClass = 'bg-secondary text-muted'; 
			else if (lowerStatus === 'no show') statusClass = 'bg-info text-dark';   

			let actionsHtml = '<div class="btn-group btn-group-sm" role="group">';
			if (!finalStatuses.includes(status)) {
				if (status === 'Pending' && !isPast) { 
					actionsHtml += `<form method="POST" action="admin/service-appointments/confirm/${sa.id}" style="display:inline; margin-right: 2px;">`; 
					actionsHtml += `<input type="hidden" name="${csrfParamName}" value="${csrfToken}"/>`;
					actionsHtml += `<button type="submit" class="btn btn-outline-success btn-sm" title="Confirm"><i class="bi bi-check-lg me-1"></i>Confirm</button></form>`;
				}
				if (status === 'Confirmed') { 
					actionsHtml += `<form method="POST" action="admin/service-appointments/done/${sa.id}" style="display:inline; margin-right: 2px;">`; 
					actionsHtml += `<input type="hidden" name="${csrfParamName}" value="${csrfToken}"/>`;
					actionsHtml += `<button type="submit" class="btn btn-outline-primary btn-sm" title="Mark Done"><i class="bi bi-check-circle-fill me-1"></i>Done</button></form>`;
				}
				if (status === 'Confirmed' && isPast) {
					actionsHtml += `<form method="POST" action="admin/service-appointments/no-show/${sa.id}" style="display:inline; margin-left: 2px;">`; 
					actionsHtml += `<input type="hidden" name="${csrfParamName}" value="${csrfToken}"/>`;
					actionsHtml += `<button type="submit" class="btn btn-outline-info btn-sm" title="Mark No Show" onclick="return confirm('Mark this service appointment as No Show?');"><i class="bi bi-person-x-fill me-1"></i>No Show</button></form>`;
				}
				if (status === 'Pending') { 
					actionsHtml += `<form method="POST" action="admin/service-appointments/reject/${sa.id}" style="display:inline; margin-right: 2px;">`; 
					actionsHtml += `<input type="hidden" name="${csrfParamName}" value="${csrfToken}"/>`;
					actionsHtml += `<button type="submit" class="btn btn-outline-warning btn-sm" title="Reject" onclick="return confirm('Reject this service request?');"><i class="bi bi-slash-circle me-1"></i>Reject</button></form>`;
				}
				if ((status === 'Pending' || status === 'Confirmed') && !isPast) { 
					actionsHtml += `<form method="POST" action="admin/service-appointments/cancel/${sa.id}" style="display:inline; margin-left: 2px;">`; 
					actionsHtml += `<input type="hidden" name="${csrfParamName}" value="${csrfToken}"/>`;
					actionsHtml += `<button type="submit" class="btn btn-outline-danger btn-sm" title="Cancel" onclick="return confirm('Cancel this service appointment?');"><i class="bi bi-x-lg me-1"></i>Cancel</button></form>`;
				}
				if (isPast && status === 'Pending') { 
					actionsHtml += `<small class="text-muted ms-2">(Past)</small>`;
				}
			} else {
				actionsHtml += `<small class="text-muted ms-2">(${status})</small>`;
			}
			actionsHtml += '</div>';

			let rowClass = '';
			if (finalStatuses.includes(status)) {
				rowClass = 'class="table-light text-muted opacity-75"';
			} else if (isPast) {
				rowClass = 'class="table-secondary text-muted"';
			}
			const patientFullName = sa.patientFullName || `${sa.patientFirstName || ''} ${sa.patientLastName || ''}`.trim() || 'N/A';
			const serviceName = sa.serviceName || 'N/A';
			const formattedApptDate = appointmentDate || 'N/A';

			const row = `
		            <tr ${rowClass}> 
		                <td>${sa.id || 'N/A'}</td>
		                <td>${patientFullName}</td>
		                <td>${serviceName}</td>
		                <td>${formattedApptDate}</td>
		                <td><span class="badge rounded-pill ${statusClass}">${status}</span></td>
		                <td>${actionsHtml}</td>
		            </tr>`;
			bookedServicesTableBody.insertAdjacentHTML('beforeend', row);
		});
	}

	const settingsForm = document.getElementById('clinicSettingsForm');
	if (settingsForm) {
		settingsForm.addEventListener('submit', function(event) {
			const errorDiv = document.getElementById('settingsErrorMessage');
			if (!errorDiv) return;
			errorDiv.textContent = ''; errorDiv.classList.add('d-none');
			let isValid = true;
			const rows = settingsForm.querySelectorAll('tbody tr');
			rows.forEach(row => {
				const dayInput = row.querySelector('input[name="days"]');
				const openingInput = row.querySelector('.opening-time');
				const closingInput = row.querySelector('.closing-time');
				if (openingInput && closingInput && openingInput.value && closingInput.value) {
					if (openingInput.value >= closingInput.value) {
						errorDiv.textContent += `Closing time must be after opening time for ${dayInput?.value || 'a day'}. `;
						isValid = false;
					}
				}
			});
			if (!isValid) { event.preventDefault(); errorDiv.classList.remove('d-none'); }
		});
	}

	if (appointmentFilterForm) {
		appointmentFilterForm.addEventListener('submit', function(event) {
			event.preventDefault();
			const formData = new FormData(this);
			const params = Object.fromEntries(formData.entries());
			for (const key in params) { if (!params[key]) { delete params[key]; } } 
			fetchAndRenderAppointments(params);
			const accordionCollapse = document.getElementById('collapseOne'); 
			if (accordionCollapse?.classList.contains('show')) { new bootstrap.Collapse(accordionCollapse).hide(); }
		});
	}
	if (resetApptFiltersBtn) {
		resetApptFiltersBtn.addEventListener('click', function() {
			appointmentFilterForm?.reset();
			fetchAndRenderAppointments(); 
		});
	}

	function setupPillFilter(pillContainer, filterKey, fetchFunction, currentFilters) {
		if (pillContainer) {
			pillContainer.addEventListener('click', function(event) {
				if (event.target.tagName === 'BUTTON') {
					pillContainer.querySelectorAll('.nav-link').forEach(btn => btn.classList.remove('active'));
					event.target.classList.add('active');
					currentFilters[filterKey] = event.target.dataset[filterKey]; 
					fetchFunction(currentFilters);
				}
			});
		}
	}
	setupPillFilter(serviceFilterPills, 'serviceId', fetchAndRenderBookedServices, currentServiceFilters);
	setupPillFilter(serviceStatusFilterPills, 'status', fetchAndRenderBookedServices, currentServiceFilters);

	if (serviceSortGroup) {
		serviceSortGroup.addEventListener('click', function(event) {
			if (event.target.tagName === 'BUTTON') {
				serviceSortGroup.querySelectorAll('.btn').forEach(btn => btn.classList.remove('active'));
				event.target.classList.add('active');
				currentServiceFilters.sort = event.target.dataset.sort;
				fetchAndRenderBookedServices(currentServiceFilters);
			}
		});
	}

	function setupTabListener(tabElement, initializationFunction, loadDataFunction, initializedFlagRef) {
		if (tabElement) {
			tabElement.addEventListener('shown.bs.tab', function(event) {
				console.log(`${event.target.id} tab shown.`);
				if (!initializedFlagRef.value) { 
					if (initializationFunction) initializationFunction();
					if (loadDataFunction) loadDataFunction(); 
					initializedFlagRef.value = true;
				} else {
				}
			});
			if (tabElement.classList.contains('active')) {
				console.log(`${tabElement.id} tab active on initial load.`);
				if (initializationFunction) initializationFunction();
				if (loadDataFunction) loadDataFunction();
				initializedFlagRef.value = true;
			}
		}
	}

	let flags = { overview: false, appointments: false, bookedServices: false, doctorReferrals: false }; 

	setupTabListener(overviewTabEl, null, loadAnalyticsData, { get value() { return flags.overview; }, set value(v) { flags.overview = v; } });
	setupTabListener(appointmentsTabEl, initializeAppointmentFilters, () => fetchAndRenderAppointments(), { get value() { return flags.appointments; }, set value(v) { flags.appointments = v; } }); 
	setupTabListener(bookedServicesTabEl, initializeBookedServicesFilters, () => fetchAndRenderBookedServices(), { get value() { return flags.bookedServices; }, set value(v) { flags.bookedServices = v; } }); 


	async function handleFetchResponse(response) {
		if (!response.ok) {
			const errorText = await response.text().catch(() => `Server returned status ${response.status}`);
			throw new Error(`HTTP error! status: ${response.status}, message: ${errorText}`);
		}
		const contentType = response.headers.get("content-type");
		if (contentType && contentType.indexOf("application/json") !== -1) {
			return response.json();
		} else {
			console.warn("Received non-JSON response, returning empty array/object.");
			return []; 
		}
	}

	document.querySelectorAll('.referral-service-date-picker').forEach(datePicker => {
		datePicker.addEventListener('change', function() {
			const selectedDate = this.value;
			const slotSelectId = this.dataset.targetSlotSelect;
			const slotSelect = document.querySelector(slotSelectId);
			const loadingIndicator = slotSelect.parentElement.querySelector('.slot-loading-indicator');

			if (!slotSelect) return;
			slotSelect.innerHTML = '<option value="">Select Date First</option>';
			slotSelect.disabled = true;

			if (selectedDate) {
				if (loadingIndicator) loadingIndicator.classList.remove('d-none');
				fetch(`api/services/available-slots?date=${selectedDate}`) 
					.then(response => {
						if (!response.ok) {
							return response.text().then(text => {
								throw new Error('Failed to load slots. Status: ' + response.status + '. Message: ' + (text || 'Server error'));
							});
						}
						return response.json();
					})
					.then(slots => {
						if (loadingIndicator) loadingIndicator.classList.add('d-none');
						slotSelect.innerHTML = '<option value="" disabled selected>Select a Time Slot</option>';
						if (slots && slots.length === 0) { 
							slotSelect.innerHTML = '<option value="" disabled>No slots available for this date</option>';
						} else if (slots) { 
							slots.forEach(slot => {
								const option = document.createElement('option');
								option.value = slot.startTimestamp; 
								const startFormatted = new Date(slot.startTimestamp).toLocaleTimeString('en-US', { hour: 'numeric', minute: '2-digit', hour12: true });
								const endFormatted = new Date(slot.endTimestamp).toLocaleTimeString('en-US', { hour: 'numeric', minute: '2-digit', hour12: true });
								option.textContent = `${startFormatted} - ${endFormatted} (${slot.remainingCapacity} slots left)`;
								slotSelect.appendChild(option);
							});
							slotSelect.disabled = false;
						} else {
							slotSelect.innerHTML = '<option value="" disabled>Error: Invalid slot data received</option>';
						}
					})
					.catch(error => {
						if (loadingIndicator) loadingIndicator.classList.add('d-none');
						console.error('Error fetching service slots for admin referral:', error);
						slotSelect.innerHTML = `<option value="" disabled>Error: ${error.message || 'Could not load slots'}</option>`;
					});
			}
		});
	});
	document.body.addEventListener('click', function(event) {
		if (event.target.matches('.admin-email-referral-btn') || event.target.closest('.admin-email-referral-btn')) {
			const button = event.target.closest('.admin-email-referral-btn');
			const referralId = button.dataset.referralId;
			const patientEmail = button.dataset.patientEmail; 
			const patientName = button.dataset.patientName;

			const recipientEmail = prompt(`Enter email to send referral letter for ${patientName} (Ref ID: ${referralId}):`, patientEmail || '');

			if (recipientEmail && referralId) {
				const emailForm = document.createElement('form');
				emailForm.method = 'POST';
				emailForm.action = `doctor/referral/${referralId}/letter/email`; 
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
					console.warn('CSRF meta tags not found for admin email referral. Submission might fail.');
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
			}
		}
	});

	const doctorReferralsTabEl = document.getElementById('doctor-referrals-tab');
	setupTabListener(doctorReferralsTabEl, null, null, { get value() { return flags.doctorReferrals; }, set value(v) { flags.doctorReferrals = v; } }); 
	if (typeof flags === 'undefined') {
	} else {
		flags.doctorReferrals = false;
	}
});
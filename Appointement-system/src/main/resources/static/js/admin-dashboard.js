document.addEventListener('DOMContentLoaded', function () {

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
        // Decide if reloading is needed or just load once
        // if (analyticsLoaded) {
        //     console.log("Analytics already loaded.");
        //     return;
        // }
        console.log("Fetching and rendering analytics data...");
        analyticsLoaded = false; // Reset flag to allow refresh if tab is revisited

        // Show loading state
        updateStatCard('pending-count', '...');
        updateStatCard('completion-rate-value', '...');
        // Add loading state for other cards/charts

        try {
            const [statusData, dailyData, workloadData, popularityData] = await Promise.all([
                fetch('/admin/api/appointment-status').then(handleFetchResponse),
                fetch('/admin/api/appointments-per-day').then(handleFetchResponse),
                fetch('/admin/api/doctor-workload').then(handleFetchResponse),
                fetch('/admin/api/service-popularity').then(handleFetchResponse)
            ]);

            updateStatCards(statusData);
            renderAppointmentStatusChart(statusData);
            renderAppointmentsPerDayChart(dailyData);
            renderDoctorWorkloadChart(workloadData);
            renderServicePopularityChart(popularityData);

            analyticsLoaded = true;

        } catch (error) {
            console.error('Error loading analytics data:', error);
            const analyticsContent = overviewTabPane?.querySelector('#analytics-content'); // Assuming content is within a div
             if(analyticsContent) {
                analyticsContent.innerHTML = `<div class="alert alert-danger">Failed to load analytics data: ${error.message}</div>`;
             } else if(overviewTabPane){
                 overviewTabPane.innerHTML = `<div class="alert alert-danger">Failed to load analytics data: ${error.message}</div>`;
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

	            // Calculate total for completion rate (excluding pending, missed, no show from "successful outcome" consideration for rate)
	            // Or define total as all non-cancelled bookings. For completion rate, typically it's Done / (Done + Cancelled + NoShow + Missed)
	            // Or simply Done / (All Booked where outcome is known)
	            const totalAppointmentsForRate = dataMap.get('Done') + dataMap.get('Cancelled') + dataMap.get('Missed') + dataMap.get('No Show');


	            updateStatCard('pending-count', pendingCount);
	            updateStatCard('missed-appointments-count', missedCount);
	            updateStatCard('no-show-appointments-count', noShowCount);

	            let rateText = 'N/A';
	            if (totalAppointmentsForRate > 0) {
	                const rate = ((doneCount / totalAppointmentsForRate) * 100);
	                rateText = isNaN(rate) ? 'N/A' : `${rate.toFixed(1)}%`;
	            } else if (doneCount > 0) { // If only "Done" appointments exist, rate is 100%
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
		        
		        // Define colors for all expected statuses
		        const statusColors = {
		            'Pending': 'rgb(255, 193, 7)',   // Yellow
		            'Confirmed': 'rgb(13, 110, 253)', // Blue
		            'Done': 'rgb(25, 135, 84)',      // Green
		            'Cancelled': 'rgb(220, 53, 69)',  // Red
		            'Missed': 'rgb(108, 117, 125)',   // Grey (Bootstrap secondary)
		            'No Show': 'rgb(255, 159, 64)'   // Orange (Bootstrap warning-ish)
		        };

		        const backgroundColors = chartData.labels.map(label => statusColors[label] || '#cccccc'); // Default color if status not in map

		        chartInstances['appointmentStatusChart'] = new Chart(ctx, {
		            type: 'doughnut', // or 'pie'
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
        const dayOrder = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"]; // Or fetch dynamically?
        const sortedLabels = []; const sortedData = []; const dataMap = new Map(chartData.labels.map((label, i) => [label, chartData.data[i]]));
        dayOrder.forEach(day => { sortedLabels.push(day); sortedData.push(dataMap.get(day) || 0); });
        chartInstances['appointmentsPerDayChart'] = new Chart(ctx, { /* ... config from previous step ... */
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
         chartInstances['doctorWorkloadChart'] = new Chart(ctx, { /* ... config from previous step ... */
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
         chartInstances['servicePopularityChart'] = new Chart(ctx, { /* ... config from previous step ... */
            type: 'bar',
            data: { labels: chartData.labels, datasets: [{ label: 'Bookings', data: chartData.data, backgroundColor: 'rgba(255, 159, 64, 0.6)', borderColor: 'rgba(255, 159, 64, 1)', borderWidth: 1 }] },
            options: { responsive: true, scales: { y: { beginAtZero: true, ticks: { stepSize: 1 } } }, plugins: { legend: { display: false } } }
         });
     }

    // --- Appointments Tab Specific Logic ---
    const appointmentsTabPane = document.getElementById('appointments');
    const appointmentsTabEl = document.getElementById('appointments-tab');
    const appointmentFilterForm = document.getElementById('appointment-filter-form');
    const appointmentsTableBody = document.getElementById('appointments-table-body');
    const resetApptFiltersBtn = appointmentsTabPane?.querySelector('#reset-filters-btn'); // Scope query
	const quickFilterContainer = document.getElementById('appointment-quick-filters'); // Get the quick filter container

	    // Function to calculate dates for period filters
	    function getDateRange(period) {
	        const today = new Date();
	        today.setHours(0, 0, 0, 0); // Start of today
	        const tomorrow = new Date(today);
	        tomorrow.setDate(today.getDate() + 1);
	        tomorrow.setMilliseconds(tomorrow.getMilliseconds() - 1); // End of today

	        const formatISO = (date) => date.toISOString().split('T')[0]; // YYYY-MM-DD

	        if (period === 'today') {
	            return { startDate: formatISO(today), endDate: formatISO(today) };
	        } else if (period === 'week') {
	            const dayOfWeek = today.getDay(); // 0 = Sunday, 1 = Monday, ..., 6 = Saturday
	            const diff = today.getDate() - dayOfWeek + (dayOfWeek === 0 ? -6 : 1); // Adjust to Monday
	            const startOfWeek = new Date(today.setDate(diff));
	            const endOfWeek = new Date(startOfWeek);
	            endOfWeek.setDate(startOfWeek.getDate() + 6); // End on Sunday
	             endOfWeek.setHours(23, 59, 59, 999); // End of Sunday

	            return { startDate: formatISO(startOfWeek), endDate: formatISO(endOfWeek) };
	        }
	        return {}; // Return empty if period is unknown
	    }


	    // Event Listener for Quick Filter Buttons (using event delegation)
	    if (quickFilterContainer) {
	        quickFilterContainer.addEventListener('click', function(event) {
	            if (event.target.tagName === 'BUTTON') {
	                // Update active state
	                quickFilterContainer.querySelectorAll('.nav-link').forEach(btn => btn.classList.remove('active'));
	                event.target.classList.add('active');

	                const filterType = event.target.dataset.filterType;
	                const filterValue = event.target.dataset.value;

	                let params = {};

	                if (filterType === 'all') {
	                    // No specific params needed, fetch all
	                } else if (filterType === 'status') {
	                    params.status = filterValue;
	                } else if (filterType === 'period') {
	                    const dates = getDateRange(filterValue);
	                    params.startDate = dates.startDate;
	                    params.endDate = dates.endDate;
	                }

	                 // Clear the detailed filter form when using quick filters for clarity
	                if (appointmentFilterForm) {
	                    appointmentFilterForm.reset();
	                    // If you have date pickers, clear them programmatically if needed
	                }

	                // Fetch and render appointments with the new parameters
	                fetchAndRenderAppointments(params);
	            }
	        });
	    }
		

	    // --- (Rest of your admin-dashboard.js code) ---

    function initializeAppointmentFilters() {
        console.log("Initializing appointment filters...");
        // Add setup for JS date pickers here if needed
    }

    async function fetchAndRenderAppointments(params = {}) {
        const query = new URLSearchParams(params).toString();
        console.log(`Workspaceing appointments with params: ${query}`);
        if (!appointmentsTableBody) return; // Exit if table body not found
        appointmentsTableBody.innerHTML = `<tr><td colspan="7" class="text-center text-muted">Loading...</td></tr>`; // Loading indicator

        try {
            const response = await fetch(`/admin/api/appointments/filter?${query}`); // Ensure this endpoint exists
            const appointments = await handleFetchResponse(response); // Use helper
            renderAppointmentTable(appointments);
        } catch (error) {
            console.error('Error fetching appointments:', error);
            appointmentsTableBody.innerHTML = `<tr><td colspan="7" class="text-center text-danger">Error loading appointments: ${error.message}</td></tr>`;
        }
    }

	function renderAppointmentTable(appointments) {
	    if (!appointmentsTableBody) return;
	    appointmentsTableBody.innerHTML = ''; // Clear previous content

	    if (!Array.isArray(appointments) || appointments.length === 0) {
	        appointmentsTableBody.innerHTML = '<tr><td colspan="7" class="text-center text-muted">No appointments found matching criteria.</td></tr>';
	        return;
	    }

		const now = new Date(); // Make sure 'now' is defined here
		    const csrfToken = document.querySelector('input[name="_csrf"]')?.value;
		    const csrfParamName = document.querySelector('input[name="_csrf"]')?.name || '_csrf';

		    appointments.forEach(appointment => {
		        const appointmentDateObj = new Date(appointment.appointmentDate);
		        const isPast = appointmentDateObj < now; // Calculate if past
		        const status = appointment.status || 'Unknown';
		        const finalStatuses = ['Done', 'Cancelled', 'Rejected', 'Missed', 'No Show']; // Define final statuses

		        const appointmentDate = formatDate(appointment.appointmentDate);
		        const createdAtDate = formatDate(appointment.createdAt);

		        // --- MODIFICATION START: Add Missed/No Show to statusClass logic ---
		        let statusClass = 'bg-dark'; // Default for unknown
		        const lowerStatus = status.toLowerCase();
		        if (lowerStatus === 'pending') statusClass = 'bg-warning text-dark';
		        else if (lowerStatus === 'confirmed') statusClass = 'bg-primary';
		        else if (lowerStatus === 'done') statusClass = 'bg-success';
		        else if (lowerStatus === 'cancelled') statusClass = 'bg-danger';
		        else if (lowerStatus === 'rejected') statusClass = 'bg-secondary'; // Assuming Rejected exists
		        else if (lowerStatus === 'missed') statusClass = 'bg-secondary text-muted'; // Style for Missed
		        else if (lowerStatus === 'no show') statusClass = 'bg-info text-dark';   // Style for No Show
		        // --- MODIFICATION END ---

		        let actionsHtml = '<div class="btn-group btn-group-sm" role="group">';

		        // --- MODIFICATION START: Wrap actions and add No Show button ---
		        // Only show actions if status is NOT final
		        if (!finalStatuses.includes(status)) {
		            // Confirm Button: Pending AND Future
		            if (status === 'Pending' && !isPast) { // Add !isPast check
		                actionsHtml += `<form method="POST" action="/admin/confirm/${appointment.appointmentId}" style="display:inline; margin-right: 2px;">`;
		                actionsHtml += `<input type="hidden" name="${csrfParamName}" value="${csrfToken}"/>`;
		                actionsHtml += `<button type="submit" class="btn btn-outline-success btn-sm" title="Confirm"><i class="bi bi-check-lg me-1"></i>Confirm</button></form>`;
		            }
		            // Mark Done Button: Confirmed (Past or Future allowed)
		            if (status === 'Confirmed') { // No change needed here based on requirement
		                actionsHtml += `<form method="POST" action="/admin/done/${appointment.appointmentId}" style="display:inline; margin-right: 2px;">`;
		                actionsHtml += `<input type="hidden" name="${csrfParamName}" value="${csrfToken}"/>`;
		                actionsHtml += `<button type="submit" class="btn btn-outline-primary btn-sm" title="Mark Done"><i class="bi bi-check-circle-fill me-1"></i>Done</button></form>`;
		            }
		            // *** ADD No Show Button: Confirmed AND Past ***
		            if (status === 'Confirmed' && isPast) {
		                 actionsHtml += `<form method="POST" action="/admin/appointments/no-show/${appointment.appointmentId}" style="display:inline; margin-left: 2px;">`; // Use correct endpoint
		                 actionsHtml += `<input type="hidden" name="${csrfParamName}" value="${csrfToken}"/>`;
		                 actionsHtml += `<button type="submit" class="btn btn-outline-info btn-sm" title="Mark No Show" onclick="return confirm('Mark this appointment as No Show?');"><i class="bi bi-person-x-fill me-1"></i>No Show</button></form>`;
		            }
		            // Cancel Button: Pending/Confirmed AND Future
		            if ((status === 'Pending' || status === 'Confirmed') && !isPast) { // Add !isPast check
		                 actionsHtml += `<form method="POST" action="/admin/cancel/${appointment.appointmentId}" style="display:inline; margin-left: 2px;">`;
		                 actionsHtml += `<input type="hidden" name="${csrfParamName}" value="${csrfToken}"/>`;
		                 actionsHtml += `<button type="submit" class="btn btn-outline-danger btn-sm" title="Cancel" onclick="return confirm('Cancel this appointment?');"><i class="bi bi-x-lg me-1"></i>Cancel</button></form>`;
		            }
		            // Past indicator if confirm/cancel might be hidden
		            if (isPast && status === 'Pending') { // Add past indicator check
		                 actionsHtml += `<small class="text-muted ms-2">(Past)</small>`;
		            }
		        } else {
		             // Display the final status text if no actions are available
		             actionsHtml += `<small class="text-muted ms-2">(${status})</small>`;
		        }
		        // --- MODIFICATION END ---
		        actionsHtml += '</div>';

		        // --- MODIFICATION START: Add conditional row class ---
		        let rowClass = '';
		        if (finalStatuses.includes(status)) {
		            rowClass = 'class="table-light text-muted opacity-75"'; // Finalized status style
		        } else if (isPast) {
		             rowClass = 'class="table-secondary text-muted"'; // Actionable, but past
		        }
		        // --- MODIFICATION END ---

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
    // --- Booked Services Tab Specific Logic ---
    const bookedServicesTabPane = document.getElementById('booked-services');
    const bookedServicesTabEl = document.getElementById('booked-services-tab');
    const serviceFilterPills = document.getElementById('service-filter-pills');
    const serviceStatusFilterPills = document.getElementById('service-status-filter-pills');
    const serviceSortGroup = document.getElementById('service-sort-group');
    const bookedServicesTableBody = document.getElementById('booked-services-table-body');

    let currentServiceFilters = { serviceId: '', status: '', sort: 'newest' };

    function initializeBookedServicesFilters() {
        console.log("Setting up booked services filters...");
        // Reset filters visually if needed when tab loads
        serviceFilterPills?.querySelector('button[data-service-id=""]')?.classList.add('active');
        serviceStatusFilterPills?.querySelector('button[data-status=""]')?.classList.add('active');
        serviceSortGroup?.querySelector('button[data-sort="newest"]')?.classList.add('active');
    }

    async function fetchAndRenderBookedServices(params = {}) {
        const query = new URLSearchParams(params).toString();
        console.log(`Workspaceing booked services with params: ${query}`);
         if (!bookedServicesTableBody) return;
        bookedServicesTableBody.innerHTML = `<tr><td colspan="6" class="text-center text-muted">Loading...</td></tr>`;

        try {
            const response = await fetch(`/admin/api/service-appointments/filter?${query}`); // Ensure this endpoint exists
            const serviceAppointments = await handleFetchResponse(response); // Use helper
            renderBookedServicesTable(serviceAppointments);
        } catch (error) {
            console.error('Error fetching booked services:', error);
            bookedServicesTableBody.innerHTML = `<tr><td colspan="6" class="text-center text-danger">Error loading booked services: ${error.message}</td></tr>`;
        }
    }

	function renderBookedServicesTable(serviceAppointments) {
	    if (!bookedServicesTableBody) return;
	    bookedServicesTableBody.innerHTML = ''; // Clear

	    if (!Array.isArray(serviceAppointments) || serviceAppointments.length === 0) {
	        bookedServicesTableBody.innerHTML = '<tr><td colspan="6" class="text-center text-muted">No booked services found matching criteria.</td></tr>'; // Colspan 6
	        return;
	    }

		const now = new Date(); // Make sure 'now' is defined here
		    const csrfToken = document.querySelector('input[name="_csrf"]')?.value;
		    const csrfParamName = document.querySelector('input[name="_csrf"]')?.name || '_csrf';

		    serviceAppointments.forEach(sa => {
		        const appointmentDateObj = new Date(sa.appointmentDate);
		        const isPast = appointmentDateObj < now; // Calculate if past
		        const status = sa.status || 'Unknown';
		        const finalStatuses = ['Done', 'Cancelled', 'Rejected', 'Missed', 'No Show']; // Define final statuses

		        const appointmentDate = formatDate(sa.appointmentDate);

		        // --- MODIFICATION START: Add Missed/No Show to statusClass logic ---
		        let statusClass = 'bg-dark'; // Default
		        const lowerStatus = status.toLowerCase();
		        if (lowerStatus === 'pending') statusClass = 'bg-warning text-dark';
		        else if (lowerStatus === 'confirmed') statusClass = 'bg-primary';
		        else if (lowerStatus === 'done') statusClass = 'bg-success';
		        else if (lowerStatus === 'cancelled') statusClass = 'bg-danger';
		        else if (lowerStatus === 'rejected') statusClass = 'bg-secondary'; // Assuming Rejected exists
		        else if (lowerStatus === 'missed') statusClass = 'bg-secondary text-muted'; // Style for Missed
		        else if (lowerStatus === 'no show') statusClass = 'bg-info text-dark';   // Style for No Show
		        // --- MODIFICATION END ---

		        let actionsHtml = '<div class="btn-group btn-group-sm" role="group">';

		        // --- MODIFICATION START: Wrap actions and add No Show button ---
		        if (!finalStatuses.includes(status)) {
		            // Confirm Button: Pending AND Future
		            if (status === 'Pending' && !isPast) { // Add !isPast check
		                actionsHtml += `<form method="POST" action="/admin/service-appointments/confirm/${sa.id}" style="display:inline; margin-right: 2px;">`;
		                actionsHtml += `<input type="hidden" name="${csrfParamName}" value="${csrfToken}"/>`;
		                actionsHtml += `<button type="submit" class="btn btn-outline-success btn-sm" title="Confirm"><i class="bi bi-check-lg me-1"></i>Confirm</button></form>`;
		            }
		            // Mark Done Button: Confirmed (Past or Future)
		            if (status === 'Confirmed') { // No change needed
		                actionsHtml += `<form method="POST" action="/admin/service-appointments/done/${sa.id}" style="display:inline; margin-right: 2px;">`;
		                actionsHtml += `<input type="hidden" name="${csrfParamName}" value="${csrfToken}"/>`;
		                actionsHtml += `<button type="submit" class="btn btn-outline-primary btn-sm" title="Mark Done"><i class="bi bi-check-circle-fill me-1"></i>Done</button></form>`;
		            }
		            // *** ADD No Show Button: Confirmed AND Past ***
		            if (status === 'Confirmed' && isPast) {
		                  actionsHtml += `<form method="POST" action="/admin/service-appointments/no-show/${sa.id}" style="display:inline; margin-left: 2px;">`; // Correct endpoint
		                  actionsHtml += `<input type="hidden" name="${csrfParamName}" value="${csrfToken}"/>`;
		                  actionsHtml += `<button type="submit" class="btn btn-outline-info btn-sm" title="Mark No Show" onclick="return confirm('Mark this service appointment as No Show?');"><i class="bi bi-person-x-fill me-1"></i>No Show</button></form>`;
		            }
		            // Reject Button: Pending (Past or Future)
		            if (status === 'Pending') { // No change needed
		                 actionsHtml += `<form method="POST" action="/admin/service-appointments/reject/${sa.id}" style="display:inline; margin-right: 2px;">`;
		                 actionsHtml += `<input type="hidden" name="${csrfParamName}" value="${csrfToken}"/>`;
		                 actionsHtml += `<button type="submit" class="btn btn-outline-warning btn-sm" title="Reject" onclick="return confirm('Reject this service request?');"><i class="bi bi-slash-circle me-1"></i>Reject</button></form>`;
		            }
		            // Cancel Button: Pending/Confirmed AND Future
		            if ((status === 'Pending' || status === 'Confirmed') && !isPast) { // Add !isPast check
		                  actionsHtml += `<form method="POST" action="/admin/service-appointments/cancel/${sa.id}" style="display:inline; margin-left: 2px;">`;
		                  actionsHtml += `<input type="hidden" name="${csrfParamName}" value="${csrfToken}"/>`;
		                  actionsHtml += `<button type="submit" class="btn btn-outline-danger btn-sm" title="Cancel" onclick="return confirm('Cancel this service appointment?');"><i class="bi bi-x-lg me-1"></i>Cancel</button></form>`;
		            }
		            // Past indicator if confirm/cancel hidden
		            if (isPast && status === 'Pending') { // Add past indicator check
		                actionsHtml += `<small class="text-muted ms-2">(Past)</small>`;
		            }
		        } else {
		             // Display the final status text if no actions are available
		             actionsHtml += `<small class="text-muted ms-2">(${status})</small>`;
		        }
		        // --- MODIFICATION END ---
		        actionsHtml += '</div>';

		        // --- MODIFICATION START: Add conditional row class ---
		        let rowClass = '';
		        if (finalStatuses.includes(status)) {
		           rowClass = 'class="table-light text-muted opacity-75"';
		        } else if (isPast) {
		             rowClass = 'class="table-secondary text-muted"';
		        }
		        // --- MODIFICATION END ---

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

    // --- Settings Tab Specific Logic ---
    const settingsForm = document.getElementById('clinicSettingsForm');
    if (settingsForm) {
        settingsForm.addEventListener('submit', function(event) {
            // Simple Client-side validation for times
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

    // --- General Event Listeners ---

    // Attach event listeners for AJAX filtering/sorting
    // Appointments Filter Form
    if (appointmentFilterForm) {
        appointmentFilterForm.addEventListener('submit', function(event) {
            event.preventDefault();
            const formData = new FormData(this);
            const params = Object.fromEntries(formData.entries());
            for (const key in params) { if (!params[key]) { delete params[key]; } } // Clean empty params
            fetchAndRenderAppointments(params);
            const accordionCollapse = document.getElementById('collapseOne'); // Close accordion
            if (accordionCollapse?.classList.contains('show')) { new bootstrap.Collapse(accordionCollapse).hide(); }
        });
    }
     // Appointments Reset Button
    if (resetApptFiltersBtn) {
        resetApptFiltersBtn.addEventListener('click', function() {
            appointmentFilterForm?.reset();
            fetchAndRenderAppointments(); // Fetch all
        });
    }

    // Booked Services Filter/Sort Controls (using event delegation)
    function setupPillFilter(pillContainer, filterKey, fetchFunction, currentFilters) {
         if(pillContainer) {
             pillContainer.addEventListener('click', function(event) {
                 if (event.target.tagName === 'BUTTON') {
                     pillContainer.querySelectorAll('.nav-link').forEach(btn => btn.classList.remove('active'));
                     event.target.classList.add('active');
                     currentFilters[filterKey] = event.target.dataset[filterKey]; // e.g., dataset.serviceId or dataset.status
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

    // --- Bootstrap Tab Event Listeners ---
    function setupTabListener(tabElement, initializationFunction, loadDataFunction, initializedFlagRef) {
         if (tabElement) {
            tabElement.addEventListener('shown.bs.tab', function (event) {
                console.log(`${event.target.id} tab shown.`);
                if (!initializedFlagRef.value) { // Use flag object
                    if(initializationFunction) initializationFunction();
                    if(loadDataFunction) loadDataFunction(); // Load data on first view
                    initializedFlagRef.value = true;
                } else {
                     // Optionally reload data every time tab is shown:
                     // if(loadDataFunction) loadDataFunction();
                }
            });
             // Check if active on initial page load
             if (tabElement.classList.contains('active')) {
                  console.log(`${tabElement.id} tab active on initial load.`);
                  if(initializationFunction) initializationFunction();
                  if(loadDataFunction) loadDataFunction();
                  initializedFlagRef.value = true;
             }
         }
    }

    // Use objects for flags so they can be passed by reference
    let flags = { overview: false, appointments: false, bookedServices: false };

    setupTabListener(overviewTabEl, null, loadAnalyticsData, { get value() { return flags.overview; }, set value(v) { flags.overview = v; } });
    setupTabListener(appointmentsTabEl, initializeAppointmentFilters, null, { get value() { return flags.appointments; }, set value(v) { flags.appointments = v; } }); // Rely on Thymeleaf initial load or trigger fetch in init func if needed
    setupTabListener(bookedServicesTabEl, initializeBookedServicesFilters, null, { get value() { return flags.bookedServices; }, set value(v) { flags.bookedServices = v; } }); // Rely on Thymeleaf initial load


    // --- Utility for handling fetch responses ---
    async function handleFetchResponse(response) {
        if (!response.ok) {
            const errorText = await response.text();
            throw new Error(`HTTP error! status: ${response.status}, message: ${errorText}`);
        }
        // Check if response is JSON before parsing
        const contentType = response.headers.get("content-type");
        if (contentType && contentType.indexOf("application/json") !== -1) {
            return response.json();
        } else {
            // Handle non-JSON responses if necessary, or throw error
            console.warn("Received non-JSON response, returning empty array/object.");
            // Depending on expected type, return [] or {} or throw error
            return [];
        }
    }
	
	// Add this to admin-dashboard.js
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
			                    if(loadingIndicator) loadingIndicator.classList.remove('d-none');
			                    fetch(`/api/services/available-slots?date=${selectedDate}`)
			                        .then(response => {
			                            if (!response.ok) {
			                                // Try to get a more specific error message
			                                return response.text().then(text => {
			                                    throw new Error('Failed to load slots. Status: ' + response.status + '. Message: ' + (text || 'Server error'));
			                                });
			                            }
			                            return response.json();
			                        })
			                        .then(slots => {
			                            if(loadingIndicator) loadingIndicator.classList.add('d-none');
			                            slotSelect.innerHTML = '<option value="" disabled selected>Select a Time Slot</option>';
			                            if (slots && slots.length === 0) { // Ensure slots is an array
			                                slotSelect.innerHTML = '<option value="" disabled>No slots available for this date</option>';
			                            } else if (slots) { // Ensure slots is not null/undefined
			                                slots.forEach(slot => {
			                                    const option = document.createElement('option');
			                                    option.value = slot.startTimestamp; // Full LocalDateTime string

			                                    // --- Corrected Text Content ---
			                                    const startFormatted = new Date(slot.startTimestamp).toLocaleTimeString('en-US', { hour: 'numeric', minute: '2-digit', hour12: true });
			                                    const endFormatted = new Date(slot.endTimestamp).toLocaleTimeString('en-US', { hour: 'numeric', minute: '2-digit', hour12: true });
			                                    option.textContent = `${startFormatted} - ${endFormatted} (${slot.remainingCapacity} slots left)`;
			                                    // --- End of Correction ---

			                                    slotSelect.appendChild(option);
			                                });
			                                slotSelect.disabled = false;
			                            } else {
			                                slotSelect.innerHTML = '<option value="" disabled>Error: Invalid slot data received</option>';
			                            }
			                        })
			                        .catch(error => {
			                            if(loadingIndicator) loadingIndicator.classList.add('d-none');
			                            console.error('Error fetching service slots for admin referral:', error);
			                            slotSelect.innerHTML = `<option value="" disabled>Error: ${error.message || 'Could not load slots'}</option>`;
			                        });
			                }
			            });
			        });
	
	

}); // End DOMContentLoaded
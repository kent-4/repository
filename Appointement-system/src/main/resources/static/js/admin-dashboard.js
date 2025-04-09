document.addEventListener("DOMContentLoaded", function () {
    const navLinks = document.querySelectorAll(".nav-link");
    const dashboardSections = document.querySelectorAll(".dashboard-section");

    // Function to hide all sections
    function hideAllSections() {
        dashboardSections.forEach((section) => {
            section.style.display = "none";
        });
    }

    // Function to activate a section and its corresponding nav link
    function showSection(sectionId) {
        hideAllSections();
        document.getElementById(sectionId).style.display = "block";
        navLinks.forEach((link) => link.classList.remove("active"));
        document
            .querySelector(`.nav-link[data-section="${sectionId}"]`)
            .classList.add("active");
        
        // Reset status tabs when switching sections
        resetStatusTabs(sectionId);
        // Reset service tabs when switching sections
        resetServiceTabs(sectionId);
        // Reset sort buttons when switching sections
        resetSortButtons(sectionId);
    }

    // Function to reset status tabs
    function resetStatusTabs(sectionId) {
        const section = document.getElementById(sectionId);
        if (section) {
            const tabs = section.querySelectorAll('.status-tab');
            tabs.forEach(tab => {
                tab.classList.remove('active');
                if (tab.dataset.status === 'all') {
                    tab.classList.add('active');
                }
            });
            
            // Apply appropriate filter based on section
            if (sectionId === "appointments") {
                filterTableRows(sectionId, 'all');
            } else if (sectionId === "booked-services") {
                filterServiceAppointments('all', 'all');
            }
        }
    }
    
    // Function to reset service tabs
    function resetServiceTabs(sectionId) {
        const section = document.getElementById(sectionId);
        if (section) {
            const tabs = section.querySelectorAll('.service-tab');
            tabs.forEach(tab => {
                tab.classList.remove('active');
                if (tab.dataset.service === 'all') {
                    tab.classList.add('active');
                }
            });
        }
    }
    
    // Function to reset sort buttons
    function resetSortButtons(sectionId) {
        const section = document.getElementById(sectionId);
        if (section) {
            const buttons = section.querySelectorAll('.sort-button');
            buttons.forEach(button => {
                button.classList.remove('active');
            });
        }
    }

    // Function to filter table rows by status
    function filterTableRows(sectionId, status) {
        const section = document.getElementById(sectionId);
        if (section) {
            const rows = section.querySelectorAll('tbody tr');
            rows.forEach(row => {
                if (status === 'all') {
                    row.classList.remove('hidden-row');
                } else {
                    const rowStatus = row.querySelector('td:nth-child(5)').textContent.trim();
                    if (rowStatus === status) {
                        row.classList.remove('hidden-row');
                    } else {
                        row.classList.add('hidden-row');
                    }
                }
            });
        }
    }
    
    // Function to filter service appointments by service ID and status
    function filterServiceAppointments(serviceId, status) {
        const section = document.getElementById("booked-services");
        if (section) {
            const rows = section.querySelectorAll('tbody tr');
            rows.forEach(row => {
                let shouldShow = true;
                
                // Check service filter
                if (serviceId !== 'all') {
                    // Get the service ID from the row
                    const serviceCell = row.querySelector('td:nth-child(3)').textContent.trim();
                    const serviceName = serviceCell; // Service name is shown in the table
                    
                    // Compare with selected service name
                    const selectedServiceName = document.querySelector(`.service-tab[data-service="${serviceId}"]`).textContent.trim();
                    if (serviceName !== selectedServiceName) {
                        shouldShow = false;
                    }
                }
                
                // Check status filter
                if (status !== 'all' && shouldShow) {
                    const rowStatus = row.querySelector('td:nth-child(5)').textContent.trim();
                    if (rowStatus !== status) {
                        shouldShow = false;
                    }
                }
                
                // Update row visibility
                if (shouldShow) {
                    row.classList.remove('hidden-row');
                } else {
                    row.classList.add('hidden-row');
                }
            });
        }
    }
    
    // Function to sort service appointments by date
    function sortServiceAppointmentsByDate(direction) {
        const section = document.getElementById("booked-services");
        if (section) {
            const tbody = section.querySelector('tbody');
            const rows = Array.from(tbody.querySelectorAll('tr:not(.hidden-row)'));
            
            // Sort rows based on appointment date
            rows.sort((a, b) => {
                const dateA = new Date(a.querySelector('.appointment-date').textContent.trim());
                const dateB = new Date(b.querySelector('.appointment-date').textContent.trim());
                
                if (direction === 'newest') {
                    return dateB - dateA; // Newest to oldest
                } else {
                    return dateA - dateB; // Oldest to newest
                }
            });
            
            // Remove existing rows
            rows.forEach(row => row.remove());
            
            // Add sorted rows back to the table
            rows.forEach(row => tbody.appendChild(row));
        }
    }

    // Initially show the appointments section
    showSection("appointments");

    // Add click event listeners to the nav links
    navLinks.forEach((link) => {
        link.addEventListener("click", function (event) {
            event.preventDefault();
            const sectionId = this.getAttribute("data-section");
            showSection(sectionId);
        });
    });

    // Add click event listeners to status tabs in appointments section
    document.querySelectorAll('#appointments .status-tab').forEach(tab => {
        tab.addEventListener('click', function() {
            const section = this.closest('.dashboard-section');
            const sectionId = section.id;
            const status = this.dataset.status;
            
            // Update active tab
            section.querySelectorAll('.status-tab').forEach(t => t.classList.remove('active'));
            this.classList.add('active');
            
            // Filter rows
            filterTableRows(sectionId, status);
        });
    });
    
    // Add click event listeners to status tabs in booked-services section
    document.querySelectorAll('#booked-services .status-tab').forEach(tab => {
        tab.addEventListener('click', function() {
            const section = this.closest('.dashboard-section');
            const status = this.dataset.status;
            
            // Update active tab
            section.querySelectorAll('.status-tab').forEach(t => t.classList.remove('active'));
            this.classList.add('active');
            
            // Get currently selected service
            const activeServiceTab = section.querySelector('.service-tab.active');
            const serviceId = activeServiceTab.dataset.service;
            
            // Filter rows by both service and status
            filterServiceAppointments(serviceId, status);
            
            // Apply current sort if any
            const activeSortButton = section.querySelector('.sort-button.active');
            if (activeSortButton) {
                sortServiceAppointmentsByDate(activeSortButton.dataset.sort);
            }
        });
    });
    
    // Add click event listeners to service tabs
    document.querySelectorAll('.service-tab').forEach(tab => {
        tab.addEventListener('click', function() {
            const section = this.closest('.dashboard-section');
            const serviceId = this.dataset.service;
            
            // Update active tab
            section.querySelectorAll('.service-tab').forEach(t => t.classList.remove('active'));
            this.classList.add('active');
            
            // Get currently selected status
            const activeStatusTab = section.querySelector('.status-tab.active');
            const status = activeStatusTab.dataset.status;
            
            // Filter rows by both service and status
            filterServiceAppointments(serviceId, status);
            
            // Apply current sort if any
            const activeSortButton = section.querySelector('.sort-button.active');
            if (activeSortButton) {
                sortServiceAppointmentsByDate(activeSortButton.dataset.sort);
            }
        });
    });
    
    // Add click event listeners to sort buttons
    document.querySelectorAll('.sort-button').forEach(button => {
        button.addEventListener('click', function() {
            const section = this.closest('.dashboard-section');
            const sortDirection = this.dataset.sort;
            
            // Update active button
            section.querySelectorAll('.sort-button').forEach(b => b.classList.remove('active'));
            this.classList.add('active');
            
            // Sort rows
            sortServiceAppointmentsByDate(sortDirection);
        });
    });

    // Validation function (moved from HTML)
    window.validateSettings = function () {
        const settingsRows = document.querySelectorAll("#clinicSettingsForm tbody tr");
        const errorMessageEl = document.getElementById("settingsErrorMessage");
        errorMessageEl.textContent = "";

        let hasError = false;

        settingsRows.forEach((row) => {
            const openingTimeInput = row.querySelector(".opening-time");
            const closingTimeInput = row.querySelector(".closing-time");
            const dayInput = row.querySelector('input[name="days"]');

            const openingTime = timeToMinutes(openingTimeInput.value);
            const closingTime = timeToMinutes(closingTimeInput.value);

            if (openingTime >= closingTime) {
                errorMessageEl.textContent += `Error: Closing time must be after opening time for ${dayInput.value}. `;
                hasError = true;
            }
        });

        return !hasError;
    };

    // Helper function (moved from HTML)
    function timeToMinutes(timeString) {
        const [hours, minutes] = timeString.split(":").map(Number);
        return hours * 60 + minutes;
    }
	
	document.addEventListener("DOMContentLoaded", function () {
	    const navLinks = document.querySelectorAll(".nav-link");
	    const dashboardSections = document.querySelectorAll(".dashboard-section");

	    // Function to hide all sections
	    function hideAllSections() {
	        dashboardSections.forEach((section) => {
	            section.style.display = "none";
	        });
	    }

	    // Function to activate a section and its corresponding nav link
	    function showSection(sectionId) {
	        hideAllSections();
	        document.getElementById(sectionId).style.display = "block";
	        navLinks.forEach((link) => link.classList.remove("active"));
	        document
	            .querySelector(`.nav-link[data-section="${sectionId}"]`)
	            .classList.add("active");

	         // Initialize or reset filters when showing the appointments section
	        if (sectionId === 'appointments') {
	            initializeAppointmentFilters();
	        }
	    }

	    // Initialize appointment filters (adapted from doctor-dashboard.js)
	    function initializeAppointmentFilters() {
	        const urlParams = new URLSearchParams(window.location.search);

	        if (urlParams.has('status')) {
	            document.getElementById('filterStatus').value = urlParams.get('status');
	        }

	        if (urlParams.has('period')) {
	            document.getElementById('filterPeriod').value = urlParams.get('period');
	        }

	        if (urlParams.has('sort')) {
	            document.getElementById('sortOrder').value = urlParams.get('sort');
	        }

	        if (urlParams.has('search')) {
	            document.getElementById('searchTerm').value = urlParams.get('search');
	        }

	        document.getElementById('searchTerm').addEventListener('keyup', function (event) {
	            if (event.key === 'Enter') {
	                document.getElementById('filterForm').submit();
	            }
	        });
	    }

	    // Initially show the appointments section
	    showSection("appointments");

	    // Add click event listeners to the nav links
	    navLinks.forEach((link) => {
	        link.addEventListener("click", function (event) {
	            event.preventDefault();
	            const sectionId = this.getAttribute("data-section");
	            showSection(sectionId);
	        });
	    });

	    // ... (rest of your admin-dashboard.js - service tabs, settings, etc.)
	});
});
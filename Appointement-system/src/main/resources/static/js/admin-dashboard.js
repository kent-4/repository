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
            filterTableRows(sectionId, 'all');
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

    // Add click event listeners to status tabs
    document.querySelectorAll('.status-tab').forEach(tab => {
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
});
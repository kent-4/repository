// Doctor dashboard JavaScript

document.addEventListener('DOMContentLoaded', function() {
    // Preserve filter selections when page reloads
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
    
    // Client-side search if needed (server-side is preferred)
    document.getElementById('searchTerm').addEventListener('keyup', function(event) {
        if (event.key === 'Enter') {
            document.getElementById('filterForm').submit();
        }
    });
});

// Function to confirm an appointment
function confirmAppointment(appointmentId) {
    if (confirm('Are you sure you want to confirm this appointment?')) {
        // Submit form to confirm appointment
        const form = document.createElement('form');
        form.method = 'POST';
        form.action = '/doctor/appointments/' + appointmentId + '/confirm';
        
        // Add CSRF token if your application uses it
        const csrfToken = document.querySelector('meta[name="_csrf"]');
        const csrfParameter = document.querySelector('meta[name="_csrf_parameter"]');
        
        if (csrfToken && csrfParameter) {
            const hiddenField = document.createElement('input');
            hiddenField.type = 'hidden';
            hiddenField.name = csrfParameter.content;
            hiddenField.value = csrfToken.content;
            form.appendChild(hiddenField);
        }
        
        document.body.appendChild(form);
        form.submit();
    }
}

// Function to mark an appointment as done
function markAppointmentDone(appointmentId) {
    if (confirm('Are you sure you want to mark this appointment as completed?')) {
        // Submit form to mark appointment as done
        const form = document.createElement('form');
        form.method = 'POST';
        form.action = '/doctor/appointments/' + appointmentId + '/done';
        
        // Add CSRF token if your application uses it
        const csrfToken = document.querySelector('meta[name="_csrf"]');
        const csrfParameter = document.querySelector('meta[name="_csrf_parameter"]');
        
        if (csrfToken && csrfParameter) {
            const hiddenField = document.createElement('input');
            hiddenField.type = 'hidden';
            hiddenField.name = csrfParameter.content;
            hiddenField.value = csrfToken.content;
            form.appendChild(hiddenField);
        }
        
        document.body.appendChild(form);
        form.submit();
    }
}
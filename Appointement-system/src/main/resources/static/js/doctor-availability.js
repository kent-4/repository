document.addEventListener('DOMContentLoaded', function() {
    // Form validation for availability
    const availabilityForm = document.getElementById('availabilityForm');
    if (availabilityForm) {
        availabilityForm.addEventListener('submit', function(e) {
            const startTime = document.getElementById('startTimestamp').value;
            const endTime = document.getElementById('endTimestamp').value;
            
            if (startTime && endTime) {
                const start = new Date(startTime);
                const end = new Date(endTime);
                
                if (start >= end) {
                    e.preventDefault();
                    alert('End time must be after start time');
                }
            }
        });
    }
    
    // Form validation for off days
    const offDayForm = document.getElementById('offDayForm');
    if (offDayForm) {
        offDayForm.addEventListener('submit', function(e) {
            const offDay = document.getElementById('offDay').value;
            const today = new Date();
            today.setHours(0, 0, 0, 0);
            
            if (offDay) {
                const selectedDate = new Date(offDay);
                
                if (selectedDate < today) {
                    e.preventDefault();
                    alert('Cannot set off days in the past');
                }
            }
        });
    }
    
    // Set minimum date for off day picker to today
    const offDayInput = document.getElementById('offDay');
    if (offDayInput) {
        const today = new Date().toISOString().split('T')[0];
        offDayInput.min = today;
    }
    
    // Set minimum datetime for availability pickers to now
    const startTimeInput = document.getElementById('startTimestamp');
    const endTimeInput = document.getElementById('endTimestamp');
    
    if (startTimeInput && endTimeInput) {
        const now = new Date();
        // Add 5 minutes to current time to avoid immediate time slots
        now.setMinutes(now.getMinutes() + 5);
        const minDateTime = now.toISOString().slice(0, 16);
        
        startTimeInput.min = minDateTime;
        endTimeInput.min = minDateTime;
        
        // Update end time min when start time changes
        startTimeInput.addEventListener('change', function() {
            if (startTimeInput.value) {
                endTimeInput.min = startTimeInput.value;
                // If current end time is before new start time, clear it
                if (endTimeInput.value && endTimeInput.value < startTimeInput.value) {
                    endTimeInput.value = '';
                }
            }
        });
    }
});
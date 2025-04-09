document.addEventListener("DOMContentLoaded", function () {
    const today = new Date().toISOString().split("T")[0];
    const todayInputs = document.querySelectorAll("input[type='date']");
    
    todayInputs.forEach(input => {
        if (!input.value) input.value = today;
    });
});

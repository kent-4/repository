document.addEventListener("DOMContentLoaded", function () {
    const password = document.getElementById("password");
    const confirmPassword = document.getElementById("confirmPassword");
    const passwordError = document.getElementById("passwordError");
    const signupButton = document.getElementById("signupButton");

    function validatePassword() {
        if (password.value !== confirmPassword.value) {
            passwordError.style.display = "block";
            signupButton.disabled = true; // Disable button if passwords don't match
        } else {
            passwordError.style.display = "none";
            signupButton.disabled = false; // Enable button if passwords match
        }
    }

    password.addEventListener("input", validatePassword);
    confirmPassword.addEventListener("input", validatePassword);
});

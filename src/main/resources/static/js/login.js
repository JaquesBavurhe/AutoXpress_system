document.addEventListener("DOMContentLoaded", function () {
    const form = document.getElementById("login-form");

    // Stop whitespace-only usernames
    form.addEventListener("submit", function (e) {
        if (form.elements["username"].value.trim() === "") {
            e.preventDefault();
            window.showSystemMessage("Please enter your username.", "Missing username");
        }
    });

    // Show / hide password
    const toggle = document.getElementById("toggle-password");
    const input = document.getElementById("password");
    toggle.addEventListener("click", function () {
        const show = input.type === "password";
        input.type = show ? "text" : "password";
        toggle.querySelector("i").className = show ? "bi bi-eye-slash" : "bi bi-eye";
    });
});

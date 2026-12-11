
document.addEventListener("DOMContentLoaded", function () {

    // Fill the reset-password modal with the row's user before it opens
    const resetModal = document.getElementById("resetModal");
    resetModal.addEventListener("show.bs.modal", function (event) {
        const button = event.relatedTarget;           // the key button that was clicked
        document.getElementById("reset-user-name").textContent = button.dataset.name;
        document.getElementById("reset-form").action = "/users/" + button.dataset.id + "/reset-password";
        resetModal.querySelector("input[name='newPassword']").value = "";
    });

    // Ask "are you sure?" before any form that has a data-confirm message
    document.querySelectorAll("form[data-confirm]").forEach(function (form) {
        form.addEventListener("submit", function (e) {
            if (!confirm(form.dataset.confirm)) {
                e.preventDefault();
            }
        });
    });
});

document.addEventListener("DOMContentLoaded", function () {

    // Fill the reset-password modal with the row's user before it opens
    const resetModal = document.getElementById("resetModal");
    resetModal.addEventListener("show.bs.modal", function (event) {
        const button = event.relatedTarget;           // the key button that was clicked
        document.getElementById("reset-user-name").textContent = button.dataset.name;
        document.getElementById("reset-form").action = "/users/" + button.dataset.id + "/reset-password";
        resetModal.querySelector("input[name='newPassword']").value = "";
    });
});

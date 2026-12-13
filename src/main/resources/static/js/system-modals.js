/* global bootstrap */
document.addEventListener("DOMContentLoaded", function () {
    const messageModal = document.getElementById("system-message-modal");
    window.showSystemMessage = function (message, title) {
        if (!messageModal) return;
        messageModal.querySelector(".modal-title").textContent = title || "Notice";
        messageModal.querySelector(".modal-body").textContent = message;
        bootstrap.Modal.getOrCreateInstance(messageModal).show();
    };
    if (messageModal && messageModal.dataset.message) {
        window.showSystemMessage(messageModal.dataset.message, messageModal.dataset.title);
    }

    const confirmModal = document.getElementById("system-confirm-modal");
    if (!confirmModal) return;
    const modal = bootstrap.Modal.getOrCreateInstance(confirmModal);
    let pendingForm = null;
    document.addEventListener("submit", function (event) {
        const form = event.target.closest("form[data-confirm]");
        if (!form || form.dataset.confirmed === "true") return;
        event.preventDefault();
        pendingForm = form;
        document.getElementById("system-confirm-message").textContent = form.dataset.confirm;
        modal.show();
    }, true);
    document.getElementById("system-confirm-accept").addEventListener("click", function () {
        if (!pendingForm) return;
        const form = pendingForm;
        pendingForm = null;
        form.dataset.confirmed = "true";
        modal.hide();
        form.requestSubmit();
    });
    confirmModal.addEventListener("hidden.bs.modal", function () { pendingForm = null; });
});

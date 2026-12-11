document.addEventListener("DOMContentLoaded", function () {

    // The same modal is used to add and to edit.
    // If the clicked button carries a data-id, we are editing.
    const modal = document.getElementById("supplierModal");
    const form = document.getElementById("supplier-form");

    modal.addEventListener("show.bs.modal", function (event) {
        const button = event.relatedTarget;
        const editing = button.dataset.id !== undefined;

        document.getElementById("supplier-modal-title").textContent =
            editing ? "Edit Supplier" : "Add Supplier";
        form.action = editing ? "/suppliers/" + button.dataset.id + "/edit" : "/suppliers/add";

        form.elements["name"].value = editing ? button.dataset.name : "";
        form.elements["phone"].value = editing ? (button.dataset.phone || "") : "";
        if (editing) {
            form.elements["country"].value = button.dataset.country;
        } else {
            form.elements["country"].selectedIndex = 0;
        }
    });

    // Live search: hide rows that don't contain the typed text
    document.getElementById("supplier-search").addEventListener("input", function () {
        const query = this.value.toLowerCase();
        document.querySelectorAll("#supplier-table tbody tr").forEach(function (row) {
            row.style.display = row.textContent.toLowerCase().includes(query) ? "" : "none";
        });
    });

    // "Are you sure?" before delete
    document.querySelectorAll("form[data-confirm]").forEach(function (f) {
        f.addEventListener("submit", function (e) {
            if (!confirm(f.dataset.confirm)) e.preventDefault();
        });
    });
});
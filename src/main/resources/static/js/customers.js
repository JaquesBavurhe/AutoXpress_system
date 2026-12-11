document.addEventListener("DOMContentLoaded", function () {

    const modal = document.getElementById("customerModal");
    const form = document.getElementById("customer-form");

    // Same modal for Add and Edit: a data-id on the clicked button means Edit
    modal.addEventListener("show.bs.modal", function (event) {
        const button = event.relatedTarget;
        const editing = button.dataset.id !== undefined;

        document.getElementById("customer-modal-title").textContent =
            editing ? "Edit Customer" : "Add Customer";
        form.action = editing ? "/customers/" + button.dataset.id + "/edit" : "/customers/add";

        form.elements["name"].value = editing ? button.dataset.name : "";
        form.elements["phone"].value = editing ? (button.dataset.phone || "") : "";
        form.elements["address"].value = editing ? (button.dataset.address || "") : "";
        if (editing) {
            form.elements["customerType"].value = button.dataset.type;
        } else {
            form.elements["customerType"].selectedIndex = 0;
        }
    });

    // Search box and type filter work together
    const searchBox = document.getElementById("customer-search");
    const typeFilter = document.getElementById("type-filter");

    function applyFilters() {
        const query = searchBox.value.toLowerCase();
        const type = typeFilter.value;

        document.querySelectorAll("#customer-table tbody tr").forEach(function (row) {
            const matchesText = row.textContent.toLowerCase().includes(query);
            const matchesType = type === "" || row.dataset.type === type;
            row.style.display = (matchesText && matchesType) ? "" : "none";
        });
    }

    searchBox.addEventListener("input", applyFilters);
    typeFilter.addEventListener("change", applyFilters);

    // "Are you sure?" before delete
    document.querySelectorAll("form[data-confirm]").forEach(function (f) {
        f.addEventListener("submit", function (e) {
            if (!confirm(f.dataset.confirm)) e.preventDefault();
        });
    });
});
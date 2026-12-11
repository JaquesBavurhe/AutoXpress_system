document.addEventListener("DOMContentLoaded", function () {

    // ---------- New job modal ----------
    const modal = document.getElementById("jobModal");
    const form = document.getElementById("job-form");
    const serviceSelect = form.elements["serviceId"];
    const priceInput = form.elements["price"];

    // Copy the chosen service's standard price into the price box (staff may still change it)
    function fillPrice() {
        const option = serviceSelect.selectedOptions[0];
        priceInput.value = option ? option.dataset.price : "";
    }

    serviceSelect.addEventListener("change", fillPrice);

    modal.addEventListener("show.bs.modal", function () {
        form.reset();
        fillPrice();
    });

    // ---------- Search box and status filter work together ----------
    const searchBox = document.getElementById("job-search");
    const statusFilter = document.getElementById("status-filter");

    function applyFilters() {
        const query = searchBox.value.toLowerCase();
        const status = statusFilter.value;

        document.querySelectorAll("#job-table tbody tr").forEach(function (row) {
            const matchesText = row.textContent.toLowerCase().includes(query);
            const matchesStatus = status === "" || row.dataset.status === status;
            row.style.display = (matchesText && matchesStatus) ? "" : "none";
        });
    }

    searchBox.addEventListener("input", applyFilters);
    statusFilter.addEventListener("change", applyFilters);

    // ---------- "Are you sure?" before Done / Delete ----------
    document.querySelectorAll("form[data-confirm]").forEach(function (f) {
        f.addEventListener("submit", function (e) {
            if (!confirm(f.dataset.confirm)) e.preventDefault();
        });
    });
});
document.addEventListener("DOMContentLoaded", function () {

    const modal = document.getElementById("productModal");
    const form = document.getElementById("product-form");

    // Same modal for Add and Edit: a data-id on the clicked button means Edit
    modal.addEventListener("show.bs.modal", function (event) {
        const button = event.relatedTarget;
        const editing = button.dataset.id !== undefined;

        document.getElementById("product-modal-title").textContent =
            editing ? "Edit Product" : "Add Product";
        form.action = editing ? "/products/" + button.dataset.id + "/edit" : "/products/add";

        form.elements["name"].value = editing ? button.dataset.name : "";
        form.elements["brand"].value = editing ? (button.dataset.brand || "") : "";
        if (editing) {
            form.elements["category"].value = button.dataset.category;
            form.elements["condition"].value = button.dataset.condition;
        } else {
            form.elements["category"].selectedIndex = 0;
            form.elements["condition"].selectedIndex = 0;
        }
    });

    // Search box and category filter work together
    const searchBox = document.getElementById("product-search");
    const categoryFilter = document.getElementById("category-filter");

    function applyFilters() {
        const query = searchBox.value.toLowerCase();
        const category = categoryFilter.value;

        document.querySelectorAll("#product-table tbody tr").forEach(function (row) {
            const matchesText = row.textContent.toLowerCase().includes(query);
            const matchesCategory = category === "" || row.dataset.category === category;
            row.style.display = (matchesText && matchesCategory) ? "" : "none";
        });
    }

    searchBox.addEventListener("input", applyFilters);
    categoryFilter.addEventListener("change", applyFilters);

    // "Are you sure?" before delete
    document.querySelectorAll("form[data-confirm]").forEach(function (f) {
        f.addEventListener("submit", function (e) {
            if (!confirm(f.dataset.confirm)) e.preventDefault();
        });
    });
});
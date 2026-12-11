document.addEventListener("DOMContentLoaded", function () {

    // ---------- Record Import modal ----------
    const stockModal = document.getElementById("stockModal");
    const stockForm = document.getElementById("stock-form");
    const costInput = stockForm.elements["unitCost"];
    const priceInput = stockForm.elements["resalePrice"];
    const marginOut = document.getElementById("margin-preview");

    // Live profit-per-unit preview while typing
    function showMargin() {
        const cost = parseFloat(costInput.value);
        const price = parseFloat(priceInput.value);

        if (isNaN(cost) || isNaN(price)) {
            marginOut.textContent = "-";
            marginOut.className = "";
            return;
        }
        const margin = price - cost;
        marginOut.textContent = "UGX " + margin.toLocaleString();
        marginOut.className = margin < 0 ? "text-danger fw-bold" : "text-success fw-bold";
    }
    costInput.addEventListener("input", showMargin);
    priceInput.addEventListener("input", showMargin);

    // Start every new import with a clean form and today's date
    stockModal.addEventListener("show.bs.modal", function () {
        stockForm.reset();
        const today = new Date().toLocaleDateString("en-CA");   // gives YYYY-MM-DD in local time
        stockForm.elements["dateImported"].value = today;
        stockForm.elements["dateImported"].max = today;          // no future dates
        showMargin();
    });

    // ---------- Change price modal ----------
    const priceModal = document.getElementById("priceModal");
    const priceForm = document.getElementById("price-form");

    priceModal.addEventListener("show.bs.modal", function (event) {
        const button = event.relatedTarget;
        document.getElementById("price-product").textContent = button.dataset.product;
        priceForm.action = "/stock/" + button.dataset.id + "/price";
        priceForm.elements["resalePrice"].value = button.dataset.price;
    });

    // ---------- Search ----------
    document.getElementById("stock-search").addEventListener("input", function () {
        const query = this.value.toLowerCase();
        document.querySelectorAll("#stock-table tbody tr").forEach(function (row) {
            row.style.display = row.textContent.toLowerCase().includes(query) ? "" : "none";
        });
    });

    // ---------- "Are you sure?" before delete ----------
    document.querySelectorAll("form[data-confirm]").forEach(function (f) {
        f.addEventListener("submit", function (e) {
            if (!confirm(f.dataset.confirm)) e.preventDefault();
        });
    });
});
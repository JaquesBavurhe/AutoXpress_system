document.addEventListener("DOMContentLoaded", function () {

    // ---------- Search box and dropdown filter work together ----------
    const searchBox = document.getElementById("sale-search");
    const filter = document.getElementById("sale-filter");

    function applyFilters() {
        const query = searchBox.value.toLowerCase();
        const choice = filter.value;

        document.querySelectorAll("#sale-table tbody tr").forEach(function (row) {
            const matchesText = row.textContent.toLowerCase().includes(query);

            let matchesFilter = true;
            if (choice === "Cash" || choice === "Deferred") {
                matchesFilter = row.dataset.type === choice;
            } else if (choice === "Owing") {
                matchesFilter = row.dataset.owing === "true";
            }

            row.style.display = (matchesText && matchesFilter) ? "" : "none";
        });
    }

    searchBox.addEventListener("input", applyFilters);
    filter.addEventListener("change", applyFilters);

    // ---------- Record payment modal ----------
    const payModal = document.getElementById("paymentModal");
    const payForm = document.getElementById("payment-form");
    const payAmount = document.getElementById("pay-amount");
    let balance = 0;

    payModal.addEventListener("show.bs.modal", function (event) {
        const button = event.relatedTarget;
        balance = parseFloat(button.dataset.balance);

        document.getElementById("pay-sale").textContent = button.dataset.id;
        document.getElementById("pay-customer").textContent = button.dataset.customer;
        document.getElementById("pay-balance").textContent = balance.toLocaleString();

        payForm.action = "/sales/" + button.dataset.id + "/payments";
        payAmount.max = balance;           // the browser blocks anything above the balance
        payAmount.value = "";
    });

    // "Full balance" button fills in the whole amount
    document.getElementById("pay-full").addEventListener("click", function () {
        payAmount.value = balance;
    });
});
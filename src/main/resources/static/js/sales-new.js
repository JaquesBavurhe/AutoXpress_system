document.addEventListener("DOMContentLoaded", function () {

    const itemSelect = document.getElementById("item-select");
    const itemQty = document.getElementById("item-qty");
    const itemMsg = document.getElementById("item-msg");
    const cartBody = document.getElementById("cart-body");
    const cartEmpty = document.getElementById("cart-empty");
    const grandTotal = document.getElementById("grand-total");
    const form = document.getElementById("sale-form");
    const formMsg = document.getElementById("form-msg");
    const saveBtn = document.getElementById("save-btn");

    // ---------- Add an item to the cart ----------
    document.getElementById("add-item").addEventListener("click", function () {
        itemMsg.textContent = "";

        const option = itemSelect.selectedOptions[0];
        if (!option || option.value === "") {
            itemMsg.textContent = "Choose an item first.";
            return;
        }

        const batchId = option.value;
        const name = option.dataset.name;
        const price = parseFloat(option.dataset.price);
        const remaining = parseInt(option.dataset.remaining, 10);
        let qty = parseInt(itemQty.value, 10);

        if (isNaN(qty) || qty < 1) {
            itemMsg.textContent = "Enter a quantity of 1 or more.";
            return;
        }

        // If this batch is already in the cart, add to that row
        const existing = cartBody.querySelector('tr[data-batch="' + batchId + '"]');
        if (existing) {
            const input = existing.querySelector('input[name="quantity"]');
            qty += parseInt(input.value, 10);
            if (qty > remaining) {
                itemMsg.textContent = "Only " + remaining + " left in this batch.";
                return;
            }
            input.value = qty;
        } else {
            if (qty > remaining) {
                itemMsg.textContent = "Only " + remaining + " left in this batch.";
                return;
            }
            addRow(batchId, name, price, remaining, qty);
        }

        itemSelect.value = "";
        itemQty.value = 1;
        recalculate();
    });

    function addRow(batchId, name, price, remaining, qty) {
        const tr = document.createElement("tr");
        tr.dataset.batch = batchId;
        tr.dataset.price = price;
        tr.innerHTML =
            '<td><span class="item-name"></span>' +
            '<input type="hidden" name="batchId" value="' + batchId + '"></td>' +
            '<td>' + price.toLocaleString() + '</td>' +
            '<td><input type="number" name="quantity" class="form-control-custom" ' +
            'style="width:100px" min="1" max="' + remaining + '" value="' + qty + '" required></td>' +
            '<td class="line-total"></td>' +
            '<td class="text-end"><button type="button" class="table-btn-action delete remove-item" ' +
            'title="Remove"><i class="bi bi-x-lg"></i></button></td>';
        tr.querySelector(".item-name").textContent = name;   // textContent keeps names safe
        cartBody.appendChild(tr);
    }

    // ---------- Totals ----------
    function recalculate() {
        let total = 0;
        cartBody.querySelectorAll("tr").forEach(function (row) {
            const qty = parseInt(row.querySelector('input[name="quantity"]').value, 10) || 0;
            const lineTotal = qty * parseFloat(row.dataset.price);
            row.querySelector(".line-total").textContent = lineTotal.toLocaleString();
            total += lineTotal;
        });
        grandTotal.textContent = total.toLocaleString();
        cartEmpty.style.display = cartBody.children.length === 0 ? "" : "none";
    }

    // Typing a new quantity, or clicking the X, in any cart row
    cartBody.addEventListener("input", recalculate);
    cartBody.addEventListener("click", function (e) {
        const button = e.target.closest(".remove-item");
        if (button) {
            button.closest("tr").remove();
            recalculate();
        }
    });

    // ---------- Cash / Deferred ----------
    const paymentType = document.getElementById("payment-type");
    const dueGroup = document.getElementById("due-group");
    const dueDate = document.getElementById("due-date");
    const customerSelect = document.getElementById("customer-id");
    const deferredOption = paymentType.querySelector('option[value="Deferred"]');

    function updatePaymentOptions() {
        const selectedCustomer = customerSelect.selectedOptions[0];
        const walkIn = selectedCustomer && selectedCustomer.dataset.walkIn === "true";
        deferredOption.hidden = walkIn;
        if (walkIn && paymentType.value === "Deferred") paymentType.value = "Cash";
        paymentType.dispatchEvent(new Event("change"));
    }

    const today = new Date().toLocaleDateString("en-CA");      // YYYY-MM-DD, local time
    dueDate.min = today;

    paymentType.addEventListener("change", function () {
        const deferred = paymentType.value === "Deferred";
        dueGroup.classList.toggle("d-none", !deferred);
        dueDate.required = deferred;

        if (deferred && dueDate.value === "") {                 // suggest 30 days from today
            const d = new Date();
            d.setDate(d.getDate() + 30);
            dueDate.value = d.toLocaleDateString("en-CA");
        }
    });
    customerSelect.addEventListener("change", updatePaymentOptions);
    updatePaymentOptions();

    // ---------- Check before saving ----------
    form.addEventListener("submit", function (e) {
        formMsg.textContent = "";

        if (cartBody.children.length === 0) {
            e.preventDefault();
            formMsg.textContent = "Add at least one item to the cart.";
            return;
        }

        saveBtn.disabled = true;                                // stops accidental double-clicks
    });

    recalculate();
});

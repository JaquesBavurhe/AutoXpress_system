document.addEventListener("DOMContentLoaded", function () {
    document.querySelectorAll("select.form-select-custom").forEach(function (select) {
        if (select.dataset.customized === "true") return;
        select.dataset.customized = "true";

        const wrapper = document.createElement("div");
        wrapper.className = "custom-select";
        select.parentNode.insertBefore(wrapper, select);
        wrapper.appendChild(select);
        select.classList.add("custom-select-native");
        select.tabIndex = -1;
        select.setAttribute("aria-hidden", "true");

        const trigger = document.createElement("button");
        trigger.type = "button";
        trigger.className = "custom-select-trigger";
        trigger.setAttribute("aria-haspopup", "listbox");
        trigger.setAttribute("aria-expanded", "false");
        const label = document.createElement("span");
        const icon = document.createElement("i");
        icon.className = "bi bi-chevron-down";
        trigger.append(label, icon);

        const menu = document.createElement("div");
        menu.className = "custom-select-menu";
        menu.setAttribute("role", "listbox");
        wrapper.append(trigger, menu);
        let activeIndex = -1;

        function refresh() {
            menu.replaceChildren();
            Array.from(select.options).forEach(function (option, index) {
                if (option.hidden) return;
                const item = document.createElement("button");
                item.type = "button";
                item.className = "custom-select-option";
                item.setAttribute("role", "option");
                item.setAttribute("aria-selected", option.selected ? "true" : "false");
                item.textContent = option.textContent;
                item.disabled = option.disabled;
                item.addEventListener("click", function () {
                    select.selectedIndex = index;
                    select.dispatchEvent(new Event("change", { bubbles: true }));
                    close();
                    trigger.focus();
                });
                menu.appendChild(item);
            });
            label.textContent = select.selectedOptions.length ? select.selectedOptions[0].textContent : "Choose...";
            trigger.disabled = select.disabled;
            trigger.classList.toggle("is-disabled", select.disabled);
        }

        function open() {
            if (select.disabled) return;
            document.querySelectorAll(".custom-select.is-open").forEach(function (other) {
                if (other !== wrapper) other.querySelector(".custom-select-trigger").click();
            });
            refresh();
            wrapper.classList.add("is-open");
            trigger.setAttribute("aria-expanded", "true");
            const options = Array.from(menu.querySelectorAll(".custom-select-option:not(:disabled)"));
            activeIndex = Math.max(0, Array.from(select.options).findIndex(function (o) { return o.selected; }));
            const active = options[Math.min(activeIndex, options.length - 1)];
            if (active) active.classList.add("is-active");
        }

        function close() {
            wrapper.classList.remove("is-open");
            trigger.setAttribute("aria-expanded", "false");
            activeIndex = -1;
        }

        trigger.addEventListener("click", function () {
            wrapper.classList.contains("is-open") ? close() : open();
        });
        trigger.addEventListener("keydown", function (event) {
            if (["ArrowDown", "ArrowUp", "Enter", " "].includes(event.key)) {
                event.preventDefault();
                if (!wrapper.classList.contains("is-open")) open();
                else {
                    const options = Array.from(menu.querySelectorAll(".custom-select-option:not(:disabled)"));
                    if (event.key === "ArrowDown") activeIndex = (activeIndex + 1) % options.length;
                    if (event.key === "ArrowUp") activeIndex = (activeIndex - 1 + options.length) % options.length;
                    options.forEach(function (option, index) { option.classList.toggle("is-active", index === activeIndex); });
                    if (event.key === "Enter" || event.key === " ") options[activeIndex]?.click();
                }
            } else if (event.key === "Escape") close();
        });
        document.addEventListener("click", function (event) { if (!wrapper.contains(event.target)) close(); });
        select.addEventListener("change", refresh);
        new MutationObserver(refresh).observe(select, { childList: true, attributes: true, subtree: true });
        refresh();
    });
});

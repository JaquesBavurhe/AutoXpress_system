document.addEventListener("DOMContentLoaded", function () {
    const sidebar = document.querySelector(".sidebar-wrapper");
    const toggleBtn = document.querySelector(".sidebar-toggle-btn");

    if (sidebar) {
        const savedScrollTop = sessionStorage.getItem("sidebarScrollTop");
        if (savedScrollTop !== null) {
            sidebar.scrollTop = Number(savedScrollTop);
            sessionStorage.removeItem("sidebarScrollTop");
        }

        const activeLink = sidebar.querySelector(".sidebar-menu-link.active");
        if (activeLink) {
            activeLink.scrollIntoView({ behavior: "smooth", block: "nearest" });
        }

        sidebar.querySelectorAll("a[href]").forEach(link => {
            link.addEventListener("click", () => {
                sessionStorage.setItem("sidebarScrollTop", String(sidebar.scrollTop));
            });
        });
    }

    // Dark overlay behind the sidebar on mobile
    const overlay = document.createElement("div");
    overlay.className = "sidebar-overlay";
    document.body.appendChild(overlay);

    if (toggleBtn && sidebar) {
        toggleBtn.addEventListener("click", function (e) {
            e.stopPropagation();
            sidebar.classList.toggle("show");
            overlay.classList.toggle("show", sidebar.classList.contains("show"));
        });
        overlay.addEventListener("click", function () {
            sidebar.classList.remove("show");
            overlay.classList.remove("show");
        });
    }

    // Desktop: minimize the sidebar
    const desktopBtn = document.querySelector("#desktop-sidebar-toggle");
    if (desktopBtn) {
        desktopBtn.addEventListener("click", function () {
            document.body.classList.toggle("sidebar-minimized");
            const icon = desktopBtn.querySelector("i");
            icon.className = document.body.classList.contains("sidebar-minimized")
                ? "bi bi-chevron-bar-right" : "bi bi-chevron-bar-left";
            // make charts redraw at the new width
            setTimeout(() => window.dispatchEvent(new Event("resize")), 300);
        });
    }

    // Fullscreen button
    const fsBtn = document.querySelector("#btn-fullscreen");
    if (fsBtn) {
        fsBtn.addEventListener("click", function () {
            if (!document.fullscreenElement) {
                document.documentElement.requestFullscreen().catch(err => console.error(err));
            } else {
                document.exitFullscreen();
            }
        });
        document.addEventListener("fullscreenchange", function () {
            fsBtn.querySelector("i").className = document.fullscreenElement
                ? "bi bi-fullscreen-exit" : "bi bi-arrows-fullscreen";
        });
    }
});

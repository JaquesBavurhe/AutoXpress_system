document.addEventListener("DOMContentLoaded", function () {

    document.getElementById("today").textContent =
        new Date().toLocaleDateString("en-GB", {
            weekday: "long", day: "numeric", month: "long", year: "numeric"
        });

    fetch("/api/dashboard/charts")
        .then(response => {
            if (!response.ok) throw new Error("HTTP " + response.status);
            return response.json();
        })
        .then(drawCharts)
        .catch(err => console.error("Could not load chart data:", err));
});

// 1500000 -> "1.5M", 25000 -> "25K"
function compact(value) {
    value = Number(value);
    if (value >= 1000000) return (value / 1000000).toFixed(1) + "M";
    if (value >= 1000) return Math.round(value / 1000) + "K";
    return String(value);
}

function drawCharts(data) {

    // ---- Revenue bar chart ----
    new ApexCharts(document.querySelector("#revenue-chart"), {
        series: [
            { name: "Product sales", data: data.sales },
            { name: "Tire clinic", data: data.clinic }
        ],
        chart: {
            type: "bar", height: 280, toolbar: { show: false },
            fontFamily: "Plus Jakarta Sans, sans-serif"
        },
        colors: ["#171A21", "#C31A21"],
        plotOptions: { bar: { columnWidth: "48%", borderRadius: 4 } },
        dataLabels: { enabled: false },
        stroke: { show: true, width: 2, colors: ["transparent"] },
        legend: { show: false },
        grid: { borderColor: "#E9EFEF", strokeDashArray: 4,
            xaxis: { lines: { show: false } } },
        xaxis: {
            categories: data.labels,
            axisBorder: { show: false }, axisTicks: { show: false },
            labels: { style: { colors: "#6C7E75", fontSize: "11px" } }
        },
        yaxis: { labels: { formatter: compact,
                style: { colors: "#6C7E75", fontSize: "11px" } } },
        tooltip: { theme: "dark",
            y: { formatter: v => "UGX " + Number(v).toLocaleString() } }
    }).render();

    // ---- Cash vs Deferred donut ----
    const paymentEl = document.querySelector("#payment-chart");
    const cash = Number(data.cash);
    const deferred = Number(data.deferred);

    if (cash + deferred === 0) {
        paymentEl.innerHTML = '<p class="text-muted-green text-center my-5">No sales yet.</p>';
        return;
    }

    new ApexCharts(paymentEl, {
        series: [cash, deferred],
        labels: ["Cash", "Deferred"],
        chart: { type: "donut", height: 250, fontFamily: "Plus Jakarta Sans, sans-serif" },
        colors: ["#171A21", "#C31A21"],
        legend: { show: false },
        dataLabels: { enabled: false },
        plotOptions: { pie: { donut: { size: "72%", labels: {
                        show: true,
                        value: { fontSize: "22px", fontWeight: 800, formatter: v => compact(v) },
                        total: { show: true, label: "Total sales", color: "#6C7E75",
                            formatter: w => compact(w.globals.seriesTotals.reduce((a, b) => a + b, 0)) }
                    } } } },
        tooltip: { theme: "dark", y: { formatter: v => "UGX " + Number(v).toLocaleString() } }
    }).render();
}

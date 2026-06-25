const overviewEl = document.getElementById("overview");
const daysInput = document.getElementById("days-input");
const refreshBtn = document.getElementById("refresh-btn");

const lists = {
    topQueries: document.getElementById("top-queries"),
    upcomingFeatures: document.getElementById("upcoming-features"),
    intentUsage: document.getElementById("intent-usage"),
    flowCompletions: document.getElementById("flow-completions"),
    menuSelections: document.getElementById("menu-selections"),
    ratings: document.getElementById("ratings"),
    languages: document.getElementById("languages"),
};

function renderList(el, items) {
    el.innerHTML = "";
    if (!items || items.length === 0) {
        el.innerHTML = '<li class="empty">No data yet — use the chatbot to generate analytics.</li>';
        return;
    }
    items.forEach((item) => {
        const li = document.createElement("li");
        li.innerHTML = `<span>${escapeHtml(item.label)}</span><span class="count">${item.count}</span>`;
        el.appendChild(li);
    });
}

function escapeHtml(text) {
    const div = document.createElement("div");
    div.textContent = text;
    return div.innerHTML;
}

function renderOverview(overview) {
    const cards = [
        ["Sessions", overview.totalSessions],
        ["Messages", overview.totalMessages],
        ["Intents matched", overview.totalIntentsMatched],
        ["Unknown requests", overview.totalUnknownIntents],
        ["Flows completed", overview.totalFlowCompletions],
        ["Ratings", overview.totalRatings],
        ["Avg rating", overview.averageRating || "—"],
    ];
    overviewEl.innerHTML = cards
        .map(
            ([label, value]) =>
                `<div class="stat-card"><div class="value">${value}</div><div class="label">${label}</div></div>`
        )
        .join("");
}

async function loadAnalytics() {
    const days = Number(daysInput.value) || 30;
    refreshBtn.disabled = true;
    refreshBtn.textContent = "Loading…";
    try {
        const res = await fetch(`/api/analytics/summary?days=${days}&limit=10`);
        if (!res.ok) throw new Error("Failed to load analytics");
        const data = await res.json();
        renderOverview(data.overview || {});
        renderList(lists.topQueries, data.topSearchQueries);
        renderList(lists.upcomingFeatures, data.upcomingFeatureRequests);
        renderList(lists.intentUsage, data.intentUsage);
        renderList(lists.flowCompletions, data.flowCompletions);
        renderList(lists.menuSelections, data.menuSelections);
        renderList(lists.ratings, data.ratingDistribution);
        renderList(lists.languages, data.languageDistribution);
    } catch (err) {
        overviewEl.innerHTML = `<p class="empty">${err.message}</p>`;
    } finally {
        refreshBtn.disabled = false;
        refreshBtn.textContent = "Refresh";
    }
}

refreshBtn.addEventListener("click", loadAnalytics);
daysInput.addEventListener("change", loadAnalytics);
loadAnalytics();

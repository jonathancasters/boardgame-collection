// Brings the first thing to correct into view, because it can be far down on a phone.
document.querySelector(".problem")?.scrollIntoView({ block: "center" });

// Copies the text of a field, for example an invite link.
document.addEventListener("click", async (event) => {
    const button = event.target.closest("[data-copy]");
    if (!button) return;
    const field = document.getElementById(button.dataset.copy);
    field.select();
    try {
        await navigator.clipboard.writeText(field.value);
    } catch {
        return; // The text stays selected, so it can still be copied by hand
    }
    const label = button.textContent;
    if (label === button.dataset.copied) return;
    button.textContent = button.dataset.copied;
    setTimeout(() => { button.textContent = label; }, 2000);
});

// Leaves empty filters out, so the address stays short enough to share.
document.addEventListener("htmx:configRequest", (event) => {
    const { parameters, verb } = event.detail;
    if (verb !== "get") return;
    for (const name of Object.keys(parameters)) {
        if (parameters[name] === "") delete parameters[name];
    }
});

// The language switch goes back to the address, and filtering changes that.
document.addEventListener("htmx:replacedInHistory", (event) => {
    document.querySelector(".languages [name=to]").value = event.detail.path;
});

// A second tap on a button that saves something does nothing.
const sending = new Set();
document.addEventListener("submit", (event) => {
    const form = event.target;
    if (form.method !== "post") return;
    if (sending.has(form)) return event.preventDefault();
    sending.add(form);
    setTimeout(() => sending.delete(form), 5000);
});
window.addEventListener("pageshow", () => sending.clear());

// "Saved" and "Logged" are news once, not when the page is opened again.
const address = new URL(location);
if (address.searchParams.has("saved") || address.searchParams.has("logged")) {
    address.searchParams.delete("saved");
    address.searchParams.delete("logged");
    history.replaceState(null, "", address);
    document.querySelector(".languages [name=to]").value = address.pathname + address.search;
}

document.querySelectorAll("[data-print], [data-check-all]").forEach((button) => { button.hidden = false; });
document.addEventListener("click", (event) => {
    if (event.target.closest("[data-print]")) window.print();
    const all = event.target.closest("[data-check-all]");
    if (!all) return;
    document.getElementsByName(all.dataset.checkAll).forEach((box) => { box.checked = true; });
});

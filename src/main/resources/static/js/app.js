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

// The switches for language and look go back to the address, and filtering changes that.
function rememberAddress(path) {
    document.querySelectorAll("footer [name=to]").forEach((field) => { field.value = path; });
}
document.addEventListener("htmx:replacedInHistory", (event) => {
    rememberAddress(event.detail.path);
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
    rememberAddress(address.pathname + address.search);
}

document.querySelectorAll("[data-print], [data-check-all]").forEach((button) => { button.hidden = false; });
document.addEventListener("click", (event) => {
    if (event.target.closest("[data-print]")) window.print();
    const all = event.target.closest("[data-check-all]");
    if (!all) return;
    document.getElementsByName(all.dataset.checkAll).forEach((box) => { box.checked = true; });
});

// Forms that open on top of the page. Without this script, the same link opens the form as a page.
document.addEventListener("click", (event) => {
    const opener = event.target.closest("[data-dialog]");
    if (opener) {
        event.preventDefault();
        document.getElementById(opener.dataset.dialog).showModal();
    } else if (event.target.closest("[data-close]") || event.target.nodeName === "DIALOG") {
        event.target.closest("dialog").close();
    }
});

// Shows which photo was chosen
document.addEventListener("change", (event) => {
    if (event.target.name === "photo" && event.target.files.length) {
        event.target.parentElement.querySelector("[data-photo-name]").textContent = event.target.files[0].name;
    }
});

// A second tap takes an optional choice back.
let chosenBefore = null;
document.addEventListener("pointerdown", (event) => {
    const choice = event.target.closest("label")?.querySelector("[data-can-undo]");
    chosenBefore = choice?.checked ? choice : null;
});
document.addEventListener("click", (event) => {
    if (event.target === chosenBefore) event.target.checked = false;
});

// The tour
document.addEventListener("change", (event) => {
    const reaction = event.target.dataset.reaction;
    if (reaction) document.getElementById("reaction").textContent = reaction;
});
const next = document.querySelector("[data-next]");
if (next) {
    const cards = document.querySelector(".cards");
    const stop = document.querySelector("[data-stop]");
    const isLast = () => cards.scrollLeft + cards.clientWidth >= cards.scrollWidth - 8;
    const update = () => {
        next.hidden = isLast();
        stop.classList.toggle("link", !isLast());
        if (isLast()) stop.textContent = next.dataset.last;
    };
    next.addEventListener("click", () => cards.scrollBy({ left: cards.clientWidth, behavior: "smooth" }));
    cards.addEventListener("scroll", update);
    update();
}

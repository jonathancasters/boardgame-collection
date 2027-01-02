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

// Opens what the phone uses to share, for example with a group chat. Not every browser can do this.
document.querySelectorAll("[data-share]").forEach((button) => {
    button.hidden = !navigator.share;
    button.addEventListener("click", () => {
        const link = document.getElementById(button.dataset.link).value;
        navigator.share({ text: button.dataset.share, url: link }).catch(() => {}); // Closed without sharing
    });
});

// Beside the shelf on a laptop, there is room for all filters.
const filters = document.querySelector(".filters details");
if (filters && matchMedia("(min-width: 64rem)").matches) filters.open = true;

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
    document.querySelectorAll("[data-here]").forEach((field) => { field.value = path; });
}
document.addEventListener("htmx:replacedInHistory", (event) => {
    rememberAddress(event.detail.path);
});

// A second tap on a button that saves something does nothing.
const sending = new Set();
function release(form) {
    sending.delete(form);
    form.removeAttribute("aria-busy");
}
document.addEventListener("submit", (event) => {
    const form = event.target;
    if (form.method !== "post") return;
    if (sending.has(form)) return event.preventDefault();
    sending.add(form);
    form.setAttribute("aria-busy", "true");
    setTimeout(() => release(form), 5000);
});
window.addEventListener("pageshow", () => sending.forEach(release));

// Votes change the order, so a double tap would hit the game that moved to the same place.
let lastTap = { time: -Infinity };
document.addEventListener("click", (event) => {
    if (!event.detail || !event.target.closest("[data-hx-post]")) return;
    const { timeStamp: time, clientX: x, clientY: y } = event;
    if (time - lastTap.time < 500 && Math.hypot(x - lastTap.x, y - lastTap.y) < 24) {
        event.preventDefault();
        event.stopPropagation();
    }
    lastTap = { time, x, y };
}, true);

// The page can be older than what it shows, for example when the game night was cancelled.
// Suggestions are an extra, and a reload would empty the field of who is typing.
const isSuggestion = (event) => event.detail.target?.id === "suggestions";
document.addEventListener("htmx:responseError", (event) => { if (!isSuggestion(event)) location.reload(); });
document.addEventListener("htmx:sendError", (event) => {
    if (isSuggestion(event)) return;
    document.querySelectorAll("[data-offline]").forEach((message) => { message.hidden = false; });
});

// "Saved" and "Logged" are news once, not when the page is opened again.
const address = new URL(location);
const news = ["saved", "logged", "answered", "tested"].filter((name) => address.searchParams.has(name));
if (news.length) {
    news.forEach((name) => address.searchParams.delete(name));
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

function isBeside(dialog, { clientX: x, clientY: y }) {
    if (dialog.nodeName !== "DIALOG") return false;
    const { left, right, top, bottom } = dialog.getBoundingClientRect();
    return x < left || x > right || y < top || y > bottom;
}

// Forms that open on top of the page. Without this script, the same link opens the form as a page.
document.addEventListener("click", (event) => {
    const opener = event.target.closest("[data-dialog]");
    if (opener) {
        const dialog = document.getElementById(opener.dataset.dialog);
        const today = new Date().toLocaleDateString("sv-SE", { timeZone: "Europe/Brussels" });
        const date = dialog.querySelector("[name=date]");
        if (date && date.max !== today) return; // Open since yesterday: the link has the right day
        event.preventDefault();
        opener.closest("[popover]")?.hidePopover();
        dialog.showModal();
    } else if (event.target.closest("[data-close]") || isBeside(event.target, event)) {
        event.target.closest("dialog").close();
    }
});

// After choosing what kind of wish it is, typing can start at once.
document.addEventListener("change", (event) => {
    if (event.target.name === "kind") document.querySelector(`.for-${event.target.value} input`).focus();
});

// Shows which photo was chosen
document.addEventListener("change", (event) => {
    const field = event.target;
    if (field.name !== "photo" || !field.files.length) return;
    const isTooLarge = field.files[0].size > 25 * 1024 * 1024;
    field.parentElement.querySelector("[data-photo-name]").textContent = isTooLarge ? field.dataset.tooLarge : field.files[0].name;
    if (isTooLarge) field.value = "";
});

// A second tap takes an optional choice back.
let chosenBefore = null;
document.addEventListener("pointerdown", (event) => {
    const choice = event.target.closest("label")?.querySelector("[data-can-undo]");
    chosenBefore = choice?.checked ? choice : null;
});
document.addEventListener("keydown", ({ key, target }) => {
    if (key === " " && target.matches("[data-can-undo]") && target.checked) chosenBefore = target;
});
function takeBack(event) {
    if (event.target !== chosenBefore) return;
    event.target.checked = false;
    if (event.type === "keyup") event.preventDefault();
    chosenBefore = null;
}
document.addEventListener("click", takeBack);
document.addEventListener("keyup", takeBack);

// Switches between light and dark at once, so nothing that was typed gets lost.
document.addEventListener("submit", (event) => {
    if (!event.target.matches("[data-look-switch]")) return;
    event.preventDefault();
    const look = event.submitter.value;
    document.documentElement.dataset.look = look.toLowerCase();
    document.querySelectorAll("[name=theme-color]").forEach((colour) => { colour.content = look === "DARK" ? "#20150f" : "#f4e6d0"; });
    document.querySelector(look === "DARK" ? ".to-light" : ".to-dark").focus();
    fetch(event.target.action, { method: "POST", body: new URLSearchParams(new FormData(event.target, event.submitter)), redirect: "manual" });
    release(event.target);
});

// The owner taps someone on the taste map
document.addEventListener("click", (event) => {
    const person = event.target.closest("[data-taste]");
    if (!person) return;
    event.preventDefault();
    document.querySelector(".tastes").classList.add("scripted");
    document.querySelectorAll(".taste").forEach((taste) => { taste.hidden = `#${taste.id}` !== person.getAttribute("href"); });
    document.querySelectorAll("[data-taste]").forEach((other) => { other.toggleAttribute("aria-current", other === person); });
    document.querySelector(".taste:not([hidden]) h3 span").focus({ preventScroll: true });
});

// The tour: every answer is said in the balloon of the same step. The title was read by then, so it makes room.
document.addEventListener("change", (event) => {
    const { reaction } = event.target.dataset;
    if (!reaction) return;
    const step = event.target.closest(".step");
    const balloon = step.querySelector(".balloon");
    // The buttons below stay where they are
    balloon.style.minHeight = `${balloon.offsetHeight}px`;
    step.querySelector("h2").classList.add("hidden");
    step.querySelector("[data-reply]").textContent = reaction;
});
const next = document.querySelector("[data-next]");
if (next) {
    const cards = document.querySelector(".cards");
    const stop = document.querySelector("[data-stop]");
    const steps = document.querySelector("[data-steps]");
    cards.querySelectorAll(".symbols").forEach((symbols) => { symbols.hidden = false; });
    cards.classList.add("sideways");
    steps.append(...Array.from(cards.children, () => document.createElement("i")));
    let shown = 0;
    const isLast = () => cards.scrollLeft + cards.clientWidth >= cards.scrollWidth - 8;
    const update = () => {
        next.hidden = isLast();
        stop.classList.toggle("link", !isLast());
        if (isLast()) stop.textContent = next.dataset.last;
        const current = Math.round(cards.scrollLeft / cards.clientWidth);
        [...cards.children].forEach((step, index) => { step.inert = index !== current; });
        // Reads the new balloon to people who cannot see it
        if (current !== shown) cards.children[current].querySelector("h2").focus({ preventScroll: true });
        shown = current;
        [...steps.children].forEach((step, index) => step.classList.toggle("reached", index <= current));
    };
    next.addEventListener("click", () => {
        cards.scrollBy({ left: cards.clientWidth, behavior: "smooth" });
        scrollTo({ top: 0, behavior: "smooth" });
    });
    cards.addEventListener("scroll", update);
    update();
}

// Lets the stopwatch run on. It starts from what the server says, because the clock of a phone can be wrong.
const opened = Date.now();
const running = document.querySelectorAll("[data-elapsed]");
if (running.length) setInterval(() => running.forEach((time) => {
    const minutes = Math.floor((Number(time.dataset.elapsed) + (Date.now() - opened) / 1000) / 60);
    const { hour, minutes: words } = time.dataset;
    time.textContent = minutes < 60 ? words.replace("#", Math.max(1, minutes)) : `${Math.floor(minutes / 60)}${hour}${minutes % 60 ? String(minutes % 60).padStart(2, "0") : ""}`;
}), 5000);

// Notifications need the permission of the phone, and an address from the maker of the browser.
const notify = document.querySelector("[data-notify]");
if (notify) {
    const say = (what, isSo = true) => { document.querySelector(`[data-notify-${what}]`).hidden = !isSo; };
    const isPossible = "serviceWorker" in navigator && "PushManager" in window && "Notification" in window;
    const button = notify.querySelector("[data-notify-button]");
    const turnOn = async () => {
        const permission = await Notification.requestPermission();
        if (permission !== "granted") return say("blocked", permission === "denied");
        await navigator.serviceWorker.register("/worker.js");
        const { pushManager } = await navigator.serviceWorker.ready;
        // One that stopped working, or has the key of an earlier database
        await (await pushManager.getSubscription())?.unsubscribe();
        const key = Uint8Array.from(atob(notify.dataset.key.replaceAll("-", "+").replaceAll("_", "/")), (letter) => letter.charCodeAt(0));
        const { endpoint, keys } = (await pushManager.subscribe({ userVisibleOnly: true, applicationServerKey: key })).toJSON();
        Object.entries({ address: endpoint, key: keys.p256dh, secret: keys.auth }).forEach(([name, value]) => { notify.elements[name].value = value; });
        notify.requestSubmit();
        return true;
    };
    button.addEventListener("click", async () => {
        ["blocked", "lost", "failed"].forEach((what) => say(what, false));
        button.disabled = true;
        // Until the next page is there, because another tap would replace the address that is on its way
        button.disabled = Boolean(await turnOn().catch(() => say("failed")));
    });
    window.addEventListener("pageshow", () => { button.disabled = false; });
    const check = async () => {
        // Only Safari on an iPhone or iPad knows whether it was opened from the home screen
        if (!isPossible) return say(navigator.standalone === false ? "home" : "never");
        const { address } = notify.dataset;
        const registration = await navigator.serviceWorker.getRegistration();
        const isWorking = Notification.permission === "granted" && address !== undefined && (await registration?.pushManager.getSubscription())?.endpoint === address;
        button.hidden = isWorking;
        if (!address || isWorking) return;
        say(Notification.permission === "denied" ? "blocked" : "lost");
        say("working", false);
    };
    check();
}

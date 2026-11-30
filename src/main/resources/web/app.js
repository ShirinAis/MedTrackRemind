const $ = (id) => document.getElementById(id);

const EVENT_TITLES = { REMINDER: "Еске салу", WARNING: "Ескерту", DANGER: "Дабыл!" };
const DOSAGE_LABELS = { TABLET: "Таблетка", INJECTION: "Инъекция", DROPS: "Тамшы" };

let schedule = [];
let conflictedDrugs = new Set();
let lastEventId = 0;

async function api(path, form) {
  const options = form ? { method: "POST", body: new URLSearchParams(new FormData(form)) } : {};
  const response = await fetch(path, options);
  const body = await response.json();
  if (!response.ok) throw new Error(body.error || response.statusText);
  return body;
}

function el(tag, className, text) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text !== undefined) node.textContent = text;
  return node;
}

function minutesOf(hhmm) {
  const [h, m] = hhmm.split(":").map(Number);
  return h * 60 + m;
}

function nowMinutes() {
  const d = new Date();
  return d.getHours() * 60 + d.getMinutes();
}

function renderTimeline() {
  const list = $("timeline");
  list.replaceChildren();
  $("schedule-count").textContent = schedule.length;
  if (!schedule.length) {
    list.append(el("li", "empty", "Кесте бос. Оң жақтағы формадан дәрі қосыңыз."));
    return;
  }
  const now = nowMinutes();
  const next = schedule.find((e) => minutesOf(e.time) >= now);
  for (const entry of schedule) {
    const item = el("li");
    if (minutesOf(entry.time) < now) item.classList.add("past");
    if (entry === next) item.classList.add("upcoming");
    if (conflictedDrugs.has(entry.drug)) item.classList.add("conflicted");
    const info = el("div");
    info.append(el("div", "drug", entry.drug), el("div", "desc", entry.description));
    item.append(el("span", "t", entry.time.slice(0, 5)), info,
      el("span", `badge ${entry.type}`, DOSAGE_LABELS[entry.type] || entry.type));
    list.append(item);
  }
}

function renderNextDose() {
  const now = nowMinutes();
  const next = schedule.find((e) => minutesOf(e.time) >= now) || schedule[0];
  if (!next) {
    $("next-drug").textContent = "—";
    $("next-desc").textContent = "Кесте бос";
    $("next-at").textContent = "--:--";
    $("next-in").textContent = "";
    return;
  }
  let wait = minutesOf(next.time) - now;
  if (wait < 0) wait += 24 * 60;
  $("next-drug").textContent = next.drug;
  $("next-desc").textContent = next.description;
  $("next-at").textContent = next.time.slice(0, 5);
  $("next-in").textContent = wait === 0 ? "дәл қазір"
    : `${Math.floor(wait / 60) ? Math.floor(wait / 60) + " сағ " : ""}${wait % 60} мин кейін`;
}

function renderConflicts(conflicts) {
  conflictedDrugs = new Set(conflicts.flatMap((c) => c.split(" + ")));
  const box = $("status-body");
  box.replaceChildren();
  $("status").classList.toggle("alarm", conflicts.length > 0);
  if (!conflicts.length) {
    const ok = el("div", "status-ok");
    const text = el("div");
    text.append(el("strong", "", "Қайшылық жоқ"), el("p", "muted", "Кестедегі дәрілер бір-бірімен үйлеседі."));
    ok.append(el("span", "status-icon", "✓"), text);
    box.append(ok);
    return;
  }
  const bad = el("div", "status-bad");
  const text = el("div");
  const list = el("ul", "conflict-list");
  conflicts.forEach((c) => list.append(el("li", "", c.replace(" + ", " ⨯ "))));
  text.append(el("strong", "", `${conflicts.length} қауіпті үйлесім`), list);
  bad.append(el("span", "status-icon", "!"), text);
  box.append(bad);
}

function renderDrugs(drugs) {
  $("drug-count").textContent = drugs.length;
  const chips = $("drugs");
  chips.replaceChildren();
  if (!drugs.length) chips.append(el("li", "empty", "Дәрі әлі қосылмаған"));
  for (const d of drugs) {
    const chip = el("li", "", d.name);
    chip.append(el("small", "", `${d.form}${d.doseMg ? " · " + d.doseMg + " мг" : ""}`));
    chips.append(chip);
  }
}

function renderPairs(pairs, drugs) {
  $("pair-count").textContent = pairs.length;
  const list = $("pairs");
  list.replaceChildren();
  if (!pairs.length) list.append(el("li", "empty", "Жұп әлі қосылмаған"));
  for (const p of pairs) {
    const item = el("li", conflictedDrugs.has(p.a) && conflictedDrugs.has(p.b) ? "hot" : "");
    item.append(el("span", "", p.a), el("span", "x", "⨯"), el("span", "", p.b));
    list.append(item);
  }
  const names = new Set([...drugs.map((d) => d.name), ...schedule.map((e) => e.drug),
    ...pairs.flatMap((p) => [p.a, p.b])]);
  $("drug-names").replaceChildren(...[...names].sort().map((n) => {
    const option = document.createElement("option");
    option.value = n;
    return option;
  }));
}

async function refresh() {
  const [scheduleRows, conflicts, drugs, pairs] = await Promise.all([
    api("/api/schedule"), api("/api/conflicts"), api("/api/drugs"), api("/api/interactions"),
  ]);
  schedule = scheduleRows;
  renderConflicts(conflicts);
  renderTimeline();
  renderNextDose();
  renderDrugs(drugs);
  renderPairs(pairs, drugs);
}

function logEvent(event) {
  const item = el("li");
  item.append(el("time", "", event.at), el("span", event.kind, event.message));
  $("log").prepend(item);
}

function toast(event) {
  const card = el("div", `toast ${event.kind}`);
  const body = el("div");
  body.append(el("strong", "", EVENT_TITLES[event.kind]), el("p", "", event.message));
  const close = el("button", "", "×");
  close.setAttribute("aria-label", "Жабу");
  close.onclick = () => card.remove();
  card.append(el("span", "", event.kind === "REMINDER" ? "💊" : "⚠️"), body, close);
  $("toasts").prepend(card);
  if (event.kind !== "DANGER") setTimeout(() => card.remove(), 8000);
  if (event.kind === "DANGER") beep();
}

function beep() {
  try {
    const ctx = new AudioContext();
    const osc = ctx.createOscillator();
    osc.frequency.value = 880;
    osc.connect(ctx.destination);
    osc.start();
    osc.stop(ctx.currentTime + 0.3);
  } catch { /* браузер дыбысқа рұқсат бермесе, тек визуалды дабыл */ }
}

async function pollEvents(showToasts) {
  try {
    const events = await api(`/api/events?after=${lastEventId}`);
    $("monitor").classList.remove("offline");
    $("monitor").lastElementChild.textContent = "Монитор белсенді";
    for (const event of events) {
      lastEventId = event.id;
      logEvent(event);
      if (showToasts) toast(event);
    }
    if (events.length && showToasts) await refresh();
  } catch {
    $("monitor").classList.add("offline");
    $("monitor").lastElementChild.textContent = "Серверге қосылу жоқ";
  }
}

function tickClock() {
  $("clock").textContent = new Date().toLocaleTimeString("kk-KZ", { hour12: false });
  if (new Date().getSeconds() === 0) {
    renderTimeline();
    renderNextDose();
  }
}

function setupTabs() {
  const tabs = document.querySelectorAll("[data-tab]");
  tabs.forEach((tab) => tab.addEventListener("click", () => {
    tabs.forEach((t) => t.setAttribute("aria-selected", String(t === tab)));
    document.querySelectorAll("[data-panel]").forEach((p) => { p.hidden = p.dataset.panel !== tab.dataset.tab; });
    $("form-error").textContent = "";
  }));
}

function setupForms() {
  document.querySelectorAll("form[data-endpoint]").forEach((form) => form.addEventListener("submit", async (e) => {
    e.preventDefault();
    $("form-error").textContent = "";
    try {
      await api(form.dataset.endpoint, form);
      form.reset();
      await refresh();
    } catch (err) {
      $("form-error").textContent = err.message;
    }
  }));
}

setupTabs();
setupForms();
tickClock();
setInterval(tickClock, 1000);
refresh().then(() => pollEvents(false)).then(() => setInterval(() => pollEvents(true), 2000));

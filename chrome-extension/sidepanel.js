const $ = (id) => document.getElementById(id);
const DEFAULTS = { url: "http://localhost:8080/api", user: "admin", pass: "admin123", autoSpeak: false };
let settings = { ...DEFAULTS };
let lastTranslation = "";

function setStatus(msg, isError = false) {
  const el = $("status");
  el.textContent = msg;
  el.className = isError ? "error" : "";
}

// ---------- settings ----------
async function loadSettings() {
  const saved = await chrome.storage.local.get(Object.keys(DEFAULTS));
  settings = { ...DEFAULTS, ...saved };
  $("url").value = settings.url;
  $("user").value = settings.user;
  $("pass").value = settings.pass;
  $("autoSpeak").checked = settings.autoSpeak;
}

$("save").onclick = async () => {
  settings.url = $("url").value.trim().replace(/\/+$/, "");
  settings.user = $("user").value;
  settings.pass = $("pass").value;
  await chrome.storage.local.set({ url: settings.url, user: settings.user, pass: settings.pass });
  setStatus("Settings saved.");
};
$("autoSpeak").onchange = (e) => {
  settings.autoSpeak = e.target.checked;
  chrome.storage.local.set({ autoSpeak: settings.autoSpeak });
};

// ---------- translation (calls the REST endpoint with Basic auth) ----------
function basicAuth(user, pass) {
  return "Basic " + btoa(unescape(encodeURIComponent(`${user}:${pass}`)));
}

async function translate() {
  const text = $("source").value.trim();
  if (!text) { setStatus("Nothing to translate.", true); return; }
  $("translate").disabled = true;
  setStatus("Translating…");
  try {
    const res = await fetch(`${settings.url}/translate`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: basicAuth(settings.user, settings.pass),
      },
      body: JSON.stringify({ text, sourceLanguage: $("lang").value, script: $("script").value }),
    });
    const data = await res.json().catch(() => ({}));
    if (res.status === 401) throw new Error("Authentication failed - check username/password in Server settings.");
    if (!res.ok) throw new Error(data.error || `Server error (HTTP ${res.status})`);
    lastTranslation = data.translation;
    $("result").textContent = lastTranslation;
    setStatus("Done.");
    if (settings.autoSpeak) speak();
  } catch (e) {
    setStatus(e.message.includes("Failed to fetch") ? "Cannot reach the server. Is it running?" : e.message, true);
  } finally {
    $("translate").disabled = false;
  }
}
$("translate").onclick = translate;

// ---------- selected text: automatic copy & paste ----------
async function getPageSelection() {
  const [tab] = await chrome.tabs.query({ active: true, currentWindow: true });
  if (!tab || !tab.id) return "";
  try {
    const [{ result }] = await chrome.scripting.executeScript({
      target: { tabId: tab.id },
      func: () => String(window.getSelection() || ""),
    });
    return (result || "").trim();
  } catch (e) {
    return ""; // restricted page (chrome://, web store, …)
  }
}

async function useText(text, autoTranslate = true) {
  if (!text) return;
  $("source").value = text;
  try { await navigator.clipboard.writeText(text); } catch (_) { /* clipboard may need focus */ }
  if (autoTranslate) await translate();
}

$("paste").onclick = async () => {
  const sel = await getPageSelection();
  if (sel) await useText(sel);
  else setStatus("No text is selected on the page.", true);
};

async function consumePending() {
  const { pendingText } = await chrome.storage.session.get("pendingText");
  if (pendingText) {
    await chrome.storage.session.remove(["pendingText", "pendingAt"]);
    await useText(pendingText);
    return true;
  }
  return false;
}

chrome.storage.onChanged.addListener((changes, area) => {
  if (area === "session" && changes.pendingText && changes.pendingText.newValue) consumePending();
});

// ---------- copy / read aloud (text-to-speech) ----------
$("copy").onclick = async () => {
  if (!lastTranslation) return;
  await navigator.clipboard.writeText(lastTranslation);
  setStatus("Translation copied.");
};

function speak() {
  if (!lastTranslation) return;
  speechSynthesis.cancel();
  const u = new SpeechSynthesisUtterance(lastTranslation);
  const voices = speechSynthesis.getVoices();
  const voice = voices.find((v) => v.lang.toLowerCase() === "ar-ma") || voices.find((v) => v.lang.toLowerCase().startsWith("ar"));
  if (voice) { u.voice = voice; u.lang = voice.lang; } else { u.lang = "ar"; }
  u.onerror = () => setStatus("No Arabic voice installed for text-to-speech.", true);
  speechSynthesis.speak(u);
}
$("speak").onclick = speak;
$("stop").onclick = () => speechSynthesis.cancel();

// ---------- speech input (voice-to-voice translation) ----------
$("mic").onclick = () => {
  const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
  if (!SR) { setStatus("Speech recognition is not supported in this browser.", true); return; }
  const rec = new SR();
  rec.lang = $("micLang").value;
  rec.interimResults = false;
  rec.onstart = () => setStatus("Listening…");
  rec.onerror = (e) => setStatus(`Speech recognition error: ${e.error}`, true);
  rec.onresult = async (e) => {
    $("autoSpeak").checked = true;
    settings.autoSpeak = true;
    await useText(e.results[0][0].transcript);
  };
  rec.start();
};

// ---------- init ----------
(async function init() {
  await loadSettings();
  if (await consumePending()) return;
  const sel = await getPageSelection(); // panel opened from the toolbar icon with text selected
  if (sel) await useText(sel);
})();

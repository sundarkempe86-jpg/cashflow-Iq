const BASE = process.env.REACT_APP_API_URL || "http://localhost:8080/api";

const authHeaders = () => ({
  "Content-Type": "application/json",
  Authorization: `Bearer ${localStorage.getItem("eiq_token") || ""}`,
});

async function api(path, options = {}) {
  const res = await fetch(BASE + path, { headers: authHeaders(), ...options });
  if (res.status === 401) { localStorage.clear(); window.location.href = "/"; }
  if (!res.ok) throw new Error(await res.text());
  return res;
}

export async function login(username, password) {
  const res = await fetch(`${BASE}/auth/login`, {
    method: "POST", headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username, password }),
  });
  if (!res.ok) throw new Error("Invalid credentials");
  return res.json();
}

export async function register(username, email, password) {
  const res = await fetch(`${BASE}/auth/register`, {
    method: "POST", headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username, email, password }),
  });
  if (!res.ok) throw new Error(await res.text());
  return res.json();
}

export const fetchSummary      = (userId) => api(`/analytics/summary?userId=${userId}`).then(r => r.json());
export const fetchTimeSeries   = (userId, range) => api(`/analytics/timeseries?userId=${userId}&range=${range}`).then(r => r.json());
export const fetchTransactions = (userId) => api(`/transactions?userId=${userId}`).then(r => r.json());
export const addTransaction    = (payload) => api("/transactions", { method: "POST", body: JSON.stringify(payload) }).then(r => r.json());
export const scanDescription   = (description) => api("/security/scan", { method: "POST", body: JSON.stringify({ description }) }).then(r => r.json());
export const aiParseText       = (text) => api("/ai/parse", { method: "POST", body: JSON.stringify({ text }) }).then(r => r.json());
export const fetchAdvisory     = (userId) => api(`/ai/advisory?userId=${userId}`).then(r => r.json());

// Reminders
export const fetchReminders  = () => api("/reminders").then(r => r.json());
export const addReminder     = (payload) => api("/reminders", { method: "POST", body: JSON.stringify(payload) }).then(r => r.json());
export const settleReminder  = (id) => api(`/reminders/settle/${id}`, { method: "POST" }).then(r => r.json());
export const deleteReminder  = (id) => api(`/reminders/${id}`, { method: "DELETE" }).then(r => r.json());

// PDF — fetch as blob and trigger browser download (fixes CORS issue with window.location)
export async function downloadPdf(userId, from, to) {
  const res = await fetch(
    `${BASE}/v1/reports/download?from=${from}&to=${to}`,
    { headers: authHeaders() }
  );
  if (!res.ok) throw new Error("PDF generation failed: " + await res.text());
  const blob = await res.blob();
  const url  = URL.createObjectURL(blob);
  const a    = document.createElement("a");
  a.href     = url;
  a.download = `ExpenseIQ_Statement_${from}_${to}.pdf`;
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(url);
}

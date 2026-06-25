import { useState } from "react";
import { addTransaction, scanDescription, aiParseText } from "../api/client";

const CATEGORIES = ["Food","Transport","Shopping","Health","Entertainment","Salary","Freelance","Other"];

export default function QuickAddModal({ onClose, onAdded, userId }) {
  const [form, setForm]       = useState({
    type: "DEBIT", amount: "", category: "Food",
    description: "", transactionDate: new Date().toISOString().split("T")[0],
  });
  const [nlText, setNlText]   = useState("");
  const [scan, setScan]       = useState(null);
  const [saving, setSaving]   = useState(false);
  const [parsing, setParsing] = useState(false);
  const [nlError, setNlError] = useState("");

  const handleChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const handleDescBlur = async () => {
    if (!form.description) return;
    try { setScan(await scanDescription(form.description)); } catch { setScan(null); }
  };

  const handleAiParse = async () => {
    if (!nlText.trim()) return;
    setParsing(true); setNlError("");
    try {
      const t = await aiParseText(nlText);
      setForm({
        type: t.type || "DEBIT",
        amount: t.amount || "",
        category: t.category || "Other",
        description: t.description || nlText,
        transactionDate: t.transactionDate || new Date().toISOString().split("T")[0],
      });
      setScan(null);
    } catch {
      setNlError("AI parse failed — please fill manually.");
    } finally { setParsing(false); }
  };

  const handleSubmit = async (e) => {
    e.preventDefault(); setSaving(true);
    try {
      await addTransaction({ ...form, userId, amount: parseFloat(form.amount) });
      onAdded(); onClose();
    } finally { setSaving(false); }
  };

  return (
    <div className="fixed inset-0 bg-black/60 flex items-center justify-center z-50 px-4">
      <div className="bg-gray-800 rounded-2xl p-6 w-full max-w-md shadow-2xl border border-gray-700">
        <div className="flex justify-between items-center mb-4">
          <h2 className="text-white font-semibold text-lg">Quick Add Transaction</h2>
          <button onClick={onClose} className="text-gray-400 hover:text-white text-xl leading-none">✕</button>
        </div>

        {/* AI Natural Language input */}
        <div className="bg-gray-900 rounded-xl p-3 mb-4 space-y-2">
          <p className="text-xs text-indigo-400 font-medium">✨ AI Quick-Add</p>
          <div className="flex gap-2">
            <input value={nlText} onChange={e => setNlText(e.target.value)}
              placeholder='e.g. "Spent ₹350 on pizza yesterday"'
              className="input-dark flex-1 text-xs" />
            <button onClick={handleAiParse} disabled={parsing}
              className="px-3 py-2 bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg text-xs font-medium
                         transition-colors disabled:opacity-50 whitespace-nowrap">
              {parsing ? "…" : "Parse"}
            </button>
          </div>
          {nlError && <p className="text-red-400 text-xs">{nlError}</p>}
        </div>

        <form onSubmit={handleSubmit} className="space-y-3">
          <div className="flex gap-2">
            {["DEBIT","CREDIT"].map(t => (
              <button key={t} type="button" onClick={() => setForm({ ...form, type: t })}
                className={`flex-1 py-2 rounded-lg text-sm font-medium transition-colors
                  ${form.type === t
                    ? t === "DEBIT" ? "bg-red-500 text-white" : "bg-green-500 text-white"
                    : "bg-gray-700 text-gray-300"}`}>
                {t}
              </button>
            ))}
          </div>

          <Field label="Amount">
            <input name="amount" type="number" min="0" step="0.01" required
              value={form.amount} onChange={handleChange} className="input-dark" placeholder="0.00" />
          </Field>

          <Field label="Category">
            <select name="category" value={form.category} onChange={handleChange} className="input-dark">
              {CATEGORIES.map(c => <option key={c}>{c}</option>)}
            </select>
          </Field>

          <Field label="Description">
            <input name="description" type="text" value={form.description}
              onChange={handleChange} onBlur={handleDescBlur}
              className="input-dark" placeholder="e.g. Grocery run" />
            {scan && (
              <p className={`text-xs mt-1 ${scan.status === "FLAGGED" ? "text-yellow-400" : "text-green-400"}`}>
                {scan.status === "FLAGGED" ? `⚠ ${scan.threatDetails}` : "✔ Description looks clean"}
              </p>
            )}
          </Field>

          <Field label="Date">
            <input name="transactionDate" type="date" value={form.transactionDate}
              onChange={handleChange} className="input-dark" />
          </Field>

          <button type="submit" disabled={saving}
            className="w-full py-2.5 bg-indigo-600 hover:bg-indigo-700 text-white rounded-xl
                       font-semibold transition-colors disabled:opacity-50">
            {saving ? "Saving…" : "Add Transaction"}
          </button>
        </form>
      </div>
    </div>
  );
}

function Field({ label, children }) {
  return (
    <div className="flex flex-col gap-1">
      <label className="text-xs text-gray-400">{label}</label>
      {children}
    </div>
  );
}

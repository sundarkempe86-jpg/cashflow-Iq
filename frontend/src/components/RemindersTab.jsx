import { useState, useEffect, useCallback } from "react";
import { fetchReminders, addReminder, settleReminder, deleteReminder } from "../api/client";

export default function RemindersTab() {
  const [reminders, setReminders] = useState([]);
  const [showForm, setShowForm]   = useState(false);
  const [form, setForm] = useState({
    personName: "", amount: "", direction: "THEY_OWE", note: "", dueDate: "",
  });
  const [saving, setSaving] = useState(false);

  const load = useCallback(() => fetchReminders().then(setReminders).catch(() => {}), []);
  useEffect(() => { load(); }, [load]);

  const handleChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const handleSubmit = async (e) => {
    e.preventDefault(); setSaving(true);
    try { await addReminder({ ...form, amount: parseFloat(form.amount) }); load(); setShowForm(false); setForm({ personName: "", amount: "", direction: "THEY_OWE", note: "", dueDate: "" }); }
    finally { setSaving(false); }
  };

  const handleSettle = async (id) => { await settleReminder(id); load(); };
  const handleDelete = async (id) => { await deleteReminder(id); load(); };

  const pending  = reminders.filter(r => !r.settled);
  const settled  = reminders.filter(r => r.settled);
  const theyOwe  = pending.filter(r => r.direction === "THEY_OWE").reduce((s, r) => s + parseFloat(r.amount), 0);
  const iOwe     = pending.filter(r => r.direction === "I_OWE").reduce((s, r) => s + parseFloat(r.amount), 0);

  return (
    <div className="space-y-5">
      {/* Summary cards */}
      <div className="grid grid-cols-2 gap-4">
        <div className="bg-gray-800 rounded-xl p-4">
          <p className="text-gray-400 text-xs">They Owe You</p>
          <p className="text-green-400 text-2xl font-bold mt-1">${theyOwe.toFixed(2)}</p>
        </div>
        <div className="bg-gray-800 rounded-xl p-4">
          <p className="text-gray-400 text-xs">You Owe Them</p>
          <p className="text-red-400 text-2xl font-bold mt-1">${iOwe.toFixed(2)}</p>
        </div>
      </div>

      {/* Header */}
      <div className="flex justify-between items-center">
        <h3 className="text-white font-semibold">Lending & Reminders</h3>
        <button onClick={() => setShowForm(v => !v)}
          className="bg-indigo-600 hover:bg-indigo-700 px-3 py-1.5 rounded-lg text-sm font-medium transition-colors">
          + New
        </button>
      </div>

      {/* Add form */}
      {showForm && (
        <form onSubmit={handleSubmit} className="bg-gray-800 rounded-xl p-4 space-y-3 border border-gray-700">
          <div className="grid grid-cols-2 gap-3">
            <Field label="Person Name">
              <input name="personName" required value={form.personName} onChange={handleChange}
                className="input-dark" placeholder="e.g. Rahul" />
            </Field>
            <Field label="Amount">
              <input name="amount" type="number" min="0" step="0.01" required
                value={form.amount} onChange={handleChange} className="input-dark" placeholder="0.00" />
            </Field>
          </div>

          <Field label="Direction">
            <div className="flex gap-2">
              {[["THEY_OWE", "They Owe Me 💰"], ["I_OWE", "I Owe Them 🤝"]].map(([val, label]) => (
                <button key={val} type="button" onClick={() => setForm({ ...form, direction: val })}
                  className={`flex-1 py-2 rounded-lg text-sm font-medium transition-colors
                    ${form.direction === val
                      ? val === "THEY_OWE" ? "bg-green-600 text-white" : "bg-red-600 text-white"
                      : "bg-gray-700 text-gray-300"}`}>
                  {label}
                </button>
              ))}
            </div>
          </Field>

          <div className="grid grid-cols-2 gap-3">
            <Field label="Note (optional)">
              <input name="note" value={form.note} onChange={handleChange}
                className="input-dark" placeholder="e.g. Lunch split" />
            </Field>
            <Field label="Due Date (optional)">
              <input name="dueDate" type="date" value={form.dueDate} onChange={handleChange} className="input-dark" />
            </Field>
          </div>

          <div className="flex gap-2">
            <button type="submit" disabled={saving}
              className="flex-1 py-2 bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg text-sm font-medium disabled:opacity-50">
              {saving ? "Saving…" : "Add Reminder"}
            </button>
            <button type="button" onClick={() => setShowForm(false)}
              className="px-4 py-2 bg-gray-700 hover:bg-gray-600 text-gray-300 rounded-lg text-sm">
              Cancel
            </button>
          </div>
        </form>
      )}

      {/* Pending reminders */}
      {pending.length === 0 ? (
        <div className="bg-gray-800 rounded-xl p-8 text-center text-gray-500 text-sm">
          No pending reminders. Click "+ New" to add one.
        </div>
      ) : (
        <div className="space-y-2">
          {pending.map(r => <ReminderCard key={r.reminderId} r={r} onSettle={handleSettle} onDelete={handleDelete} />)}
        </div>
      )}

      {/* Settled */}
      {settled.length > 0 && (
        <details className="group">
          <summary className="text-gray-400 text-sm cursor-pointer select-none hover:text-gray-300">
            ✓ {settled.length} Settled
          </summary>
          <div className="mt-2 space-y-2 opacity-60">
            {settled.map(r => <ReminderCard key={r.reminderId} r={r} onDelete={handleDelete} />)}
          </div>
        </details>
      )}
    </div>
  );
}

function ReminderCard({ r, onSettle, onDelete }) {
  const isOverdue = !r.settled && r.dueDate && new Date(r.dueDate) < new Date();

  return (
    <div className={`bg-gray-800 rounded-xl p-4 flex items-center justify-between gap-3 border
      ${r.settled ? "border-gray-700" : isOverdue ? "border-red-700/50" : "border-gray-700"}`}>
      <div className="flex items-center gap-3 min-w-0">
        <div className={`w-2 h-2 rounded-full flex-shrink-0 ${r.direction === "THEY_OWE" ? "bg-green-400" : "bg-red-400"}`} />
        <div className="min-w-0">
          <p className="text-white font-medium text-sm truncate">{r.personName}</p>
          <p className="text-gray-400 text-xs truncate">{r.note || (r.direction === "THEY_OWE" ? "Owes you" : "You owe")}</p>
          {r.dueDate && <p className={`text-xs mt-0.5 ${isOverdue ? "text-red-400" : "text-gray-500"}`}>
            {isOverdue ? "⚠ Overdue: " : "Due: "}{r.dueDate}
          </p>}
        </div>
      </div>
      <div className="flex items-center gap-2 flex-shrink-0">
        <span className={`text-lg font-bold ${r.direction === "THEY_OWE" ? "text-green-400" : "text-red-400"}`}>
          ${parseFloat(r.amount).toFixed(2)}
        </span>
        {!r.settled && onSettle && (
          <button onClick={() => onSettle(r.reminderId)}
            className="px-2 py-1 bg-green-800 hover:bg-green-700 text-green-300 rounded-lg text-xs transition-colors">
            ✓ Settle
          </button>
        )}
        <button onClick={() => onDelete(r.reminderId)}
          className="px-2 py-1 bg-gray-700 hover:bg-red-800 text-gray-400 hover:text-red-300 rounded-lg text-xs transition-colors">
          ✕
        </button>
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

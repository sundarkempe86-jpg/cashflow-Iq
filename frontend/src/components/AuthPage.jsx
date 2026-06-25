import { useState } from "react";
import { login, register } from "../api/client";
import Logo from "./Logo";

export default function AuthPage({ onAuth }) {
  const [mode, setMode]       = useState("login");
  const [form, setForm]       = useState({ username: "", email: "", password: "" });
  const [error, setError]     = useState("");
  const [loading, setLoading] = useState(false);

  const handle = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const submit = async (e) => {
    e.preventDefault(); setError(""); setLoading(true);
    try {
      const data = mode === "login"
        ? await login(form.username, form.password)
        : await register(form.username, form.email, form.password);
      localStorage.setItem("eiq_token",    data.token);
      localStorage.setItem("eiq_userId",   data.userId);
      localStorage.setItem("eiq_username", data.username);
      onAuth(data);
    } catch (err) {
      setError(err.message || "Something went wrong");
    } finally { setLoading(false); }
  };

  return (
    <div className="min-h-screen bg-gray-900 flex items-center justify-center px-4">
      <div className="w-full max-w-md">
        {/* Brand */}
        <div className="text-center mb-8">
          <div className="flex justify-center mb-3">
            <img src="/logo.svg" alt="CashFlow IQ" className="w-16 h-16" />
          </div>
          <h1 className="text-3xl font-extrabold text-white mt-2 tracking-tight">
            <span className="text-white">CashFlow</span><span className="text-indigo-400"> IQ</span>
          </h1>
          <p className="text-gray-400 text-sm mt-1">Smart Financial Tracking with AI</p>
        </div>

        <div className="bg-gray-800 rounded-2xl p-8 shadow-2xl border border-gray-700">
          {/* Tab toggle */}
          <div className="flex bg-gray-900 rounded-xl p-1 mb-6">
            {["login", "register"].map((m) => (
              <button key={m} onClick={() => { setMode(m); setError(""); }}
                className={`flex-1 py-2 rounded-lg text-sm font-medium capitalize transition-colors
                  ${mode === m ? "bg-indigo-600 text-white" : "text-gray-400 hover:text-white"}`}>
                {m}
              </button>
            ))}
          </div>

          <form onSubmit={submit} className="space-y-4">
            <Field label="Username">
              <input name="username" required value={form.username} onChange={handle}
                className="input-dark" placeholder="Enter username" />
            </Field>

            {mode === "register" && (
              <Field label="Email">
                <input name="email" type="email" required value={form.email} onChange={handle}
                  className="input-dark" placeholder="you@example.com" />
              </Field>
            )}

            <Field label="Password">
              <input name="password" type="password" required value={form.password} onChange={handle}
                className="input-dark" placeholder="••••••••" />
            </Field>

            {error && <p className="text-red-400 text-sm bg-red-900/30 px-3 py-2 rounded-lg">{error}</p>}

            <button type="submit" disabled={loading}
              className="w-full py-3 bg-indigo-600 hover:bg-indigo-700 text-white rounded-xl font-semibold
                         transition-colors disabled:opacity-50 mt-2">
              {loading ? "Please wait…" : mode === "login" ? "Sign In" : "Create Account"}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}

function Field({ label, children }) {
  return (
    <div className="flex flex-col gap-1">
      <label className="text-xs text-gray-400 font-medium">{label}</label>
      {children}
    </div>
  );
}

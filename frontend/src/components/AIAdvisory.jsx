import { useState, useEffect } from "react";
import { fetchAdvisory } from "../api/client";

export default function AIAdvisory({ userId }) {
  const [text, setText]     = useState("");
  const [loading, setLoad]  = useState(false);
  const [open, setOpen]     = useState(false);

  const load = async () => {
    setLoad(true);
    try { const d = await fetchAdvisory(userId); setText(d.advisory); }
    catch { setText("• Advisory unavailable. Configure OPENAI_API_KEY to enable."); }
    finally { setLoad(false); }
  };

  useEffect(() => { if (open && !text) load(); }, [open]);

  // Render simple markdown bullet points
  const renderMarkdown = (md) =>
    md.split("\n").filter(Boolean).map((line, i) => {
      const clean = line.replace(/^\*+\s?/, "• ").replace(/\*\*(.*?)\*\*/g, "$1");
      return <p key={i} className="text-gray-300 text-sm leading-relaxed">{clean}</p>;
    });

  return (
    <div className="bg-gray-800 rounded-xl border border-indigo-800/50">
      <button onClick={() => setOpen(o => !o)}
        className="w-full flex items-center justify-between px-5 py-4">
        <div className="flex items-center gap-2">
          <span className="text-indigo-400 text-lg">🤖</span>
          <span className="text-white font-semibold text-sm">AI Financial Advisor</span>
        </div>
        <span className="text-gray-400 text-xs">{open ? "▲ Hide" : "▼ Show"}</span>
      </button>

      {open && (
        <div className="px-5 pb-5 space-y-2">
          {loading ? (
            <p className="text-gray-400 text-sm animate-pulse">Analyzing your spending…</p>
          ) : text ? renderMarkdown(text) : null}
          <button onClick={load} disabled={loading}
            className="mt-3 text-xs text-indigo-400 hover:text-indigo-300 transition-colors disabled:opacity-50">
            ↻ Refresh Advisory
          </button>
        </div>
      )}
    </div>
  );
}

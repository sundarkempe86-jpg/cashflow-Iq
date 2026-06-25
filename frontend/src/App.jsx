import { useState } from "react";
import AuthPage         from "./components/AuthPage";
import SummaryCards     from "./components/SummaryCards";
import CategoryDoughnut from "./components/CategoryDoughnut";
import WealthTrendChart from "./components/WealthTrendChart";
import TimeSeriesChart  from "./components/TimeSeriesChart";
import SecurityTab      from "./components/SecurityTab";
import QuickAddModal    from "./components/QuickAddModal";
import AIAdvisory       from "./components/AIAdvisory";
import RemindersTab     from "./components/RemindersTab";
import HistoryTab       from "./components/HistoryTab";
import Logo             from "./components/Logo";
import { useDashboard } from "./hooks/useDashboard";
import { downloadPdf }  from "./api/client";

const TABS = ["dashboard", "history", "reminders", "security"];

export default function App() {
  const [auth, setAuth] = useState(() => {
    const token    = localStorage.getItem("eiq_token");
    const userId   = localStorage.getItem("eiq_userId");
    const username = localStorage.getItem("eiq_username");
    return token ? { token, userId: parseInt(userId), username } : null;
  });

  const [tab, setTab]           = useState("dashboard");
  const [showModal, setModal]   = useState(false);
  const [pdfRange, setPdfRange] = useState({
    from: new Date(new Date().getFullYear(), new Date().getMonth(), 1).toISOString().split("T")[0],
    to:   new Date().toISOString().split("T")[0],
  });
  const [pdfLoading, setPdfLoading] = useState(false);
  const [pdfError, setPdfError]     = useState("");

  const userId = auth?.userId ?? 1;
  const { summary, transactions, loading, reload } = useDashboard(userId, !!auth);

  const logout = () => { localStorage.clear(); setAuth(null); };

  const handleDownloadPdf = async () => {
    setPdfLoading(true); setPdfError("");
    try { await downloadPdf(userId, pdfRange.from, pdfRange.to); }
    catch (e) { setPdfError("PDF failed: " + e.message); }
    finally { setPdfLoading(false); }
  };

  if (!auth) return <AuthPage onAuth={setAuth} />;

  return (
    <div className="min-h-screen bg-gray-900 text-white font-sans">
      {/* Header */}
      <header className="bg-gray-800 border-b border-gray-700 px-4 py-3 flex items-center justify-between gap-3">

        {/* Brand logo */}
        <Logo size="sm" />

        {/* Nav tabs */}
        <nav className="flex gap-1 text-sm">
          {TABS.map(t => (
            <button key={t} onClick={() => setTab(t)}
              className={`capitalize px-3 py-1.5 rounded-lg transition-colors
                ${tab === t ? "bg-indigo-600 text-white" : "text-gray-400 hover:text-white"}`}>
              {t}
            </button>
          ))}
        </nav>

        {/* Right controls */}
        <div className="flex items-center gap-2 flex-shrink-0">
          <div className="flex items-center gap-1">
            <input type="date" value={pdfRange.from}
              onChange={e => setPdfRange(p => ({ ...p, from: e.target.value }))}
              className="bg-gray-700 text-gray-300 text-xs px-2 py-1 rounded-lg border border-gray-600 w-32" />
            <span className="text-gray-500 text-xs">–</span>
            <input type="date" value={pdfRange.to}
              onChange={e => setPdfRange(p => ({ ...p, to: e.target.value }))}
              className="bg-gray-700 text-gray-300 text-xs px-2 py-1 rounded-lg border border-gray-600 w-32" />
            <button onClick={handleDownloadPdf} disabled={pdfLoading}
              className="bg-emerald-700 hover:bg-emerald-600 disabled:opacity-50 px-3 py-1.5 rounded-lg text-xs font-medium transition-colors whitespace-nowrap">
              {pdfLoading ? "…" : "⬇ Statement"}
            </button>
          </div>
          {pdfError && <p className="text-red-400 text-xs">{pdfError}</p>}

          <button onClick={() => setModal(true)}
            className="bg-indigo-600 hover:bg-indigo-700 px-3 py-1.5 rounded-lg text-sm font-medium transition-colors">
            + Add
          </button>

          <span className="text-gray-500 text-xs hidden md:block">👤 {auth.username}</span>

          <button onClick={logout}
            className="text-gray-400 hover:text-white text-xs px-2 py-1.5 rounded-lg transition-colors">
            Sign out
          </button>
        </div>
      </header>

      <main className="max-w-6xl mx-auto px-4 py-6 space-y-5">
        {loading ? (
          <div className="flex items-center justify-center py-24">
            <div className="text-gray-400 text-sm animate-pulse">Loading your data…</div>
          </div>
        ) : (
          <>
            {tab === "dashboard" && (
              <>
                <SummaryCards
                  credited={summary?.totalCredited}
                  debited={summary?.totalDebited}
                  netBalance={summary?.netBalance}
                  flagged={summary?.flaggedCount}
                />
                <TimeSeriesChart userId={userId} />
                <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
                  <CategoryDoughnut data={summary?.categoryPercentages} />
                  <WealthTrendChart data={summary?.cumulativeBalance} />
                </div>
                <AIAdvisory userId={userId} />
              </>
            )}
            {tab === "history"   && <HistoryTab transactions={transactions} />}
            {tab === "reminders" && <RemindersTab />}
            {tab === "security"  && <SecurityTab transactions={transactions} />}
          </>
        )}
      </main>

      {showModal && (
        <QuickAddModal userId={userId} onClose={() => setModal(false)} onAdded={reload} />
      )}
    </div>
  );
}

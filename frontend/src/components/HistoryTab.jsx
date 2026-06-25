import { useState, useMemo } from "react";

const CATEGORIES = ["All","Food","Transport","Shopping","Health","Entertainment","Salary","Freelance","Other"];

export default function HistoryTab({ transactions }) {
  const [search, setSearch]     = useState("");
  const [typeFilter, setType]   = useState("All");
  const [catFilter, setCat]     = useState("All");
  const [statusFilter, setStatus] = useState("All");
  const [page, setPage]         = useState(1);
  const PER_PAGE = 15;

  const filtered = useMemo(() => {
    return transactions.filter(t => {
      const matchSearch = !search ||
        t.description?.toLowerCase().includes(search.toLowerCase()) ||
        t.category?.toLowerCase().includes(search.toLowerCase());
      const matchType   = typeFilter === "All"   || t.type === typeFilter;
      const matchCat    = catFilter  === "All"   || t.category === catFilter;
      const matchStatus = statusFilter === "All" || t.securityStatus === statusFilter;
      return matchSearch && matchType && matchCat && matchStatus;
    });
  }, [transactions, search, typeFilter, catFilter, statusFilter]);

  const totalPages = Math.max(1, Math.ceil(filtered.length / PER_PAGE));
  const paginated  = filtered.slice((page - 1) * PER_PAGE, page * PER_PAGE);

  const totalCredit = filtered.filter(t => t.type === "CREDIT").reduce((s, t) => s + parseFloat(t.amount), 0);
  const totalDebit  = filtered.filter(t => t.type === "DEBIT").reduce((s, t) => s + parseFloat(t.amount), 0);

  const reset = () => { setSearch(""); setType("All"); setCat("All"); setStatus("All"); setPage(1); };

  return (
    <div className="space-y-4">
      {/* Filters */}
      <div className="bg-gray-800 rounded-xl p-4 space-y-3">
        <div className="flex gap-2 flex-wrap">
          <input value={search} onChange={e => { setSearch(e.target.value); setPage(1); }}
            placeholder="Search description or category…"
            className="input-dark flex-1 min-w-48" />
          <button onClick={reset} className="px-3 py-2 bg-gray-700 hover:bg-gray-600 text-gray-400 rounded-lg text-xs">
            Reset
          </button>
        </div>
        <div className="flex gap-2 flex-wrap">
          {/* Type filter */}
          {["All","CREDIT","DEBIT"].map(v => (
            <button key={v} onClick={() => { setType(v); setPage(1); }}
              className={`px-3 py-1 rounded-lg text-xs font-medium transition-colors
                ${typeFilter === v
                  ? v === "CREDIT" ? "bg-green-600 text-white"
                  : v === "DEBIT"  ? "bg-red-600 text-white"
                  : "bg-indigo-600 text-white"
                  : "bg-gray-700 text-gray-400 hover:text-white"}`}>
              {v}
            </button>
          ))}
          <div className="w-px bg-gray-700" />
          {/* Status filter */}
          {["All","CLEAN","FLAGGED"].map(v => (
            <button key={v} onClick={() => { setStatus(v); setPage(1); }}
              className={`px-3 py-1 rounded-lg text-xs font-medium transition-colors
                ${statusFilter === v
                  ? v === "FLAGGED" ? "bg-yellow-600 text-white"
                  : v === "CLEAN"   ? "bg-green-700 text-white"
                  : "bg-indigo-600 text-white"
                  : "bg-gray-700 text-gray-400 hover:text-white"}`}>
              {v}
            </button>
          ))}
          <div className="w-px bg-gray-700" />
          {/* Category filter */}
          <select value={catFilter} onChange={e => { setCat(e.target.value); setPage(1); }}
            className="bg-gray-700 border border-gray-600 text-gray-300 text-xs rounded-lg px-2 py-1 focus:outline-none focus:border-indigo-500">
            {CATEGORIES.map(c => <option key={c}>{c}</option>)}
          </select>
        </div>
      </div>

      {/* Stats row */}
      <div className="grid grid-cols-3 gap-3 text-center">
        <div className="bg-gray-800 rounded-xl p-3">
          <p className="text-gray-400 text-xs">Filtered Results</p>
          <p className="text-white font-bold text-lg">{filtered.length}</p>
        </div>
        <div className="bg-gray-800 rounded-xl p-3">
          <p className="text-gray-400 text-xs">Total In</p>
          <p className="text-green-400 font-bold text-lg">+${totalCredit.toFixed(2)}</p>
        </div>
        <div className="bg-gray-800 rounded-xl p-3">
          <p className="text-gray-400 text-xs">Total Out</p>
          <p className="text-red-400 font-bold text-lg">-${totalDebit.toFixed(2)}</p>
        </div>
      </div>

      {/* Table */}
      <div className="bg-gray-800 rounded-xl overflow-hidden">
        {paginated.length === 0 ? (
          <div className="py-16 text-center text-gray-500 text-sm">No transactions match your filters.</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead className="bg-gray-700 text-gray-400 uppercase text-xs">
                <tr>
                  {["Date","Type","Category","Amount","Description","Security"].map(h => (
                    <th key={h} className="px-4 py-3 text-left">{h}</th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {paginated.map(t => (
                  <tr key={t.transactionId} className="border-t border-gray-700 hover:bg-gray-750">
                    <td className="px-4 py-3 text-gray-400 whitespace-nowrap">{t.transactionDate}</td>
                    <td className={`px-4 py-3 font-medium ${t.type === "CREDIT" ? "text-green-400" : "text-red-400"}`}>{t.type}</td>
                    <td className="px-4 py-3 text-gray-300">{t.category}</td>
                    <td className={`px-4 py-3 font-semibold ${t.type === "CREDIT" ? "text-green-400" : "text-red-400"}`}>
                      {t.type === "CREDIT" ? "+" : "-"}${parseFloat(t.amount).toFixed(2)}
                    </td>
                    <td className="px-4 py-3 text-gray-400 max-w-xs truncate">{t.description}</td>
                    <td className="px-4 py-3">
                      <span className={`px-2 py-0.5 rounded-full text-xs font-medium
                        ${t.securityStatus === "FLAGGED" ? "bg-yellow-900 text-yellow-400" : "bg-green-900 text-green-400"}`}>
                        {t.securityStatus}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Pagination */}
      {totalPages > 1 && (
        <div className="flex items-center justify-center gap-2">
          <button onClick={() => setPage(p => Math.max(1, p - 1))} disabled={page === 1}
            className="px-3 py-1.5 bg-gray-700 hover:bg-gray-600 text-gray-300 rounded-lg text-sm disabled:opacity-40">
            ‹ Prev
          </button>
          <span className="text-gray-400 text-sm">Page {page} of {totalPages}</span>
          <button onClick={() => setPage(p => Math.min(totalPages, p + 1))} disabled={page === totalPages}
            className="px-3 py-1.5 bg-gray-700 hover:bg-gray-600 text-gray-300 rounded-lg text-sm disabled:opacity-40">
            Next ›
          </button>
        </div>
      )}
    </div>
  );
}

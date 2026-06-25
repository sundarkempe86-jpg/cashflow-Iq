import { useState, useEffect } from "react";
import { fetchTimeSeries } from "../api/client";
import { AreaChart, Area, BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer } from "recharts";

const RANGES = ["day", "week", "month", "year"];

export default function TimeSeriesChart({ userId }) {
  const [range, setRange]   = useState("week");
  const [data, setData]     = useState([]);
  const [loading, setLoad]  = useState(true);

  useEffect(() => {
    setLoad(true);
    fetchTimeSeries(userId, range)
      .then(rows => setData(rows.map(r => ({
        label:  r.label,
        credit: parseFloat(r.credit ?? 0),
        debit:  parseFloat(r.debit  ?? 0),
      }))))
      .catch(() => setData([]))
      .finally(() => setLoad(false));
  }, [userId, range]);

  return (
    <div className="bg-gray-800 rounded-xl p-4">
      <div className="flex items-center justify-between mb-4">
        <h3 className="text-gray-300 font-semibold">Income vs Expenses</h3>
        <div className="flex bg-gray-900 rounded-lg p-1 gap-1">
          {RANGES.map(r => (
            <button key={r} onClick={() => setRange(r)}
              className={`capitalize px-3 py-1 rounded-md text-xs font-medium transition-colors
                ${range === r ? "bg-indigo-600 text-white" : "text-gray-400 hover:text-white"}`}>
              {r}
            </button>
          ))}
        </div>
      </div>

      {loading ? (
        <div className="h-56 flex items-center justify-center text-gray-500 text-sm">Loading…</div>
      ) : data.length === 0 ? (
        <div className="h-56 flex items-center justify-center text-gray-500 text-sm">No data for this range</div>
      ) : (
        <ResponsiveContainer width="100%" height={220}>
          <BarChart data={data} barCategoryGap="30%">
            <CartesianGrid strokeDasharray="3 3" stroke="#374151" />
            <XAxis dataKey="label" stroke="#6b7280" tick={{ fontSize: 10 }} />
            <YAxis stroke="#6b7280" tick={{ fontSize: 10 }} tickFormatter={v => `$${v}`} />
            <Tooltip contentStyle={{ background: "#1f2937", border: "none", borderRadius: 8 }}
                     formatter={v => [`$${parseFloat(v).toFixed(2)}`]} />
            <Legend wrapperStyle={{ fontSize: 11, color: "#9ca3af" }} />
            <Bar dataKey="credit" name="Income"  fill="#22c55e" radius={[4,4,0,0]} />
            <Bar dataKey="debit"  name="Expense" fill="#ef4444" radius={[4,4,0,0]} />
          </BarChart>
        </ResponsiveContainer>
      )}
    </div>
  );
}

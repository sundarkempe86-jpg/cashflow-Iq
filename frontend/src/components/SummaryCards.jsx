export default function SummaryCards({ credited, debited, netBalance, flagged }) {
  const cards = [
    { label: "Total Credited", value: `$${credited?.toFixed(2) ?? "0.00"}`, color: "text-green-400" },
    { label: "Total Debited",  value: `$${debited?.toFixed(2)  ?? "0.00"}`, color: "text-red-400"   },
    { label: "Net Balance",    value: `$${netBalance?.toFixed(2) ?? "0.00"}`,
      color: (netBalance ?? 0) >= 0 ? "text-green-400" : "text-red-400" },
    { label: "Flagged Entries", value: flagged ?? 0, color: "text-yellow-400" },
  ];

  return (
    <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
      {cards.map((c) => (
        <div key={c.label} className="bg-gray-800 rounded-xl p-4 flex flex-col gap-1">
          <span className="text-gray-400 text-sm">{c.label}</span>
          <span className={`text-2xl font-bold ${c.color}`}>{c.value}</span>
        </div>
      ))}
    </div>
  );
}

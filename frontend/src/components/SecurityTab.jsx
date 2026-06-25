export default function SecurityTab({ transactions }) {
  const total   = transactions?.length ?? 0;
  const flagged = transactions?.filter((t) => t.securityStatus === "FLAGGED") ?? [];
  const clean   = total - flagged.length;
  const threatPct = total > 0 ? Math.round((flagged.length / total) * 100) : 0;

  return (
    <div className="bg-gray-800 rounded-xl p-5 space-y-4">
      <h3 className="text-gray-200 font-semibold text-lg">Security Status</h3>

      {/* Metrics row */}
      <div className="grid grid-cols-3 gap-3 text-center">
        <Metric label="Scanned"  value={total}          color="text-blue-400"   />
        <Metric label="Clean"    value={clean}           color="text-green-400"  />
        <Metric label="Flagged"  value={flagged.length}  color="text-yellow-400" />
      </div>

      {/* Threat level bar */}
      <div>
        <div className="flex justify-between text-xs text-gray-400 mb-1">
          <span>Threat Level</span><span>{threatPct}%</span>
        </div>
        <div className="w-full bg-gray-700 rounded-full h-2">
          <div className="h-2 rounded-full bg-yellow-400 transition-all"
               style={{ width: `${threatPct}%` }} />
        </div>
      </div>

      {/* Audit list */}
      {flagged.length > 0 && (
        <div className="space-y-2 max-h-52 overflow-y-auto">
          <p className="text-xs text-gray-400 uppercase tracking-wide">Flagged Audit Log</p>
          {flagged.map((t) => (
            <div key={t.transactionId} className="bg-gray-900 rounded-lg p-3 flex justify-between items-start gap-2">
              <div>
                <p className="text-sm text-red-400 font-medium">{t.threatDetails}</p>
                <p className="text-xs text-gray-400 mt-0.5 truncate max-w-xs">{t.description}</p>
              </div>
              <span className="text-xs text-gray-500 whitespace-nowrap">{t.transactionDate}</span>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

function Metric({ label, value, color }) {
  return (
    <div className="bg-gray-900 rounded-lg p-3">
      <p className={`text-xl font-bold ${color}`}>{value}</p>
      <p className="text-xs text-gray-400">{label}</p>
    </div>
  );
}

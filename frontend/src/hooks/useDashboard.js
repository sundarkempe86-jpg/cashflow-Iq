import { useState, useEffect, useCallback } from "react";
import { fetchSummary, fetchTransactions } from "../api/client";

export function useDashboard(userId, enabled = true) {
  const [summary, setSummary]           = useState(null);
  const [transactions, setTransactions] = useState([]);
  const [loading, setLoading]           = useState(true);

  const load = useCallback(async () => {
    if (!enabled || !userId) return;
    setLoading(true);
    try {
      const [s, t] = await Promise.all([
        fetchSummary(userId),
        fetchTransactions(userId),
      ]);
      setSummary(s);
      setTransactions(t);
    } catch (err) {
      console.error("Dashboard load error:", err);
    } finally {
      setLoading(false);
    }
  }, [userId, enabled]);

  useEffect(() => { load(); }, [load]);

  return { summary, transactions, loading, reload: load };
}

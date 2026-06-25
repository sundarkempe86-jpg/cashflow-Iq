import { PieChart, Pie, Cell, Tooltip, Legend, ResponsiveContainer } from "recharts";

const COLORS = ["#6366f1","#22d3ee","#f59e0b","#10b981","#f43f5e","#a78bfa","#fb923c","#94a3b8"];

export default function CategoryDoughnut({ data }) {
  const chartData = Object.entries(data ?? {}).map(([name, value]) => ({ name, value: parseFloat(value) }));

  return (
    <div className="bg-gray-800 rounded-xl p-4 h-72">
      <h3 className="text-gray-300 font-semibold mb-2">Spending by Category</h3>
      <ResponsiveContainer width="100%" height="90%">
        <PieChart>
          <Pie data={chartData} cx="50%" cy="50%" innerRadius={55} outerRadius={90}
               dataKey="value" nameKey="name">
            {chartData.map((_, i) => <Cell key={i} fill={COLORS[i % COLORS.length]} />)}
          </Pie>
          <Tooltip formatter={(v) => `${v}%`} contentStyle={{ background: "#1f2937", border: "none" }} />
          <Legend wrapperStyle={{ fontSize: 12, color: "#9ca3af" }} />
        </PieChart>
      </ResponsiveContainer>
    </div>
  );
}

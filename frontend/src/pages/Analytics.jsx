import { useEffect, useMemo, useState } from "react";
import {
  ResponsiveContainer,
  LineChart,
  Line,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
  PieChart,
  Pie,
  Cell,
  Legend,
  BarChart,
  Bar,
} from "recharts";
import { Users, AlertTriangle, Percent, RefreshCw } from "lucide-react";
import { getHistory } from "../api/predictions";
import StatCard from "../components/StatCard";
import Spinner from "../components/Spinner";

const RISK_COLORS = { HIGH: "#ef4444", MEDIUM: "#f59e0b", LOW: "#10b981" };

export default function Analytics() {
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      setHistory(await getHistory(200));
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const stats = useMemo(() => {
    const total = history.length;
    const high = history.filter((h) => h.riskLevel === "HIGH").length;
    const avg =
      total === 0
        ? 0
        : history.reduce((s, h) => s + (h.churnProbability || 0), 0) / total;
    return { total, high, avg };
  }, [history]);

  const riskDistribution = useMemo(() => {
    const counts = { HIGH: 0, MEDIUM: 0, LOW: 0 };
    history.forEach((h) => {
      counts[h.riskLevel] = (counts[h.riskLevel] || 0) + 1;
    });
    return Object.entries(counts)
      .filter(([, v]) => v > 0)
      .map(([name, value]) => ({ name, value }));
  }, [history]);

  // Average churn probability per day (chronological).
  const trend = useMemo(() => {
    const byDay = {};
    history.forEach((h) => {
      if (!h.createdAt) return;
      const day = new Date(h.createdAt).toISOString().slice(0, 10);
      byDay[day] = byDay[day] || { day, sum: 0, n: 0 };
      byDay[day].sum += h.churnProbability || 0;
      byDay[day].n += 1;
    });
    return Object.values(byDay)
      .sort((a, b) => a.day.localeCompare(b.day))
      .map((d) => ({
        day: d.day.slice(5),
        avgChurn: Number(((d.sum / d.n) * 100).toFixed(1)),
        count: d.n,
      }));
  }, [history]);

  // Churn rate by contract type.
  const byContract = useMemo(() => {
    const m = {};
    history.forEach((h) => {
      const c = h.contract || "Unknown";
      m[c] = m[c] || { contract: c, churn: 0, total: 0 };
      m[c].total += 1;
      if (h.churnPrediction) m[c].churn += 1;
    });
    return Object.values(m).map((x) => ({
      contract: x.contract,
      churnRate: Number(((x.churn / x.total) * 100).toFixed(1)),
    }));
  }, [history]);

  if (loading) {
    return (
      <div className="flex h-64 items-center justify-center">
        <Spinner label="Loading analytics…" />
      </div>
    );
  }

  return (
    <div>
      <header className="mb-6 flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-800">Analytics</h1>
          <p className="text-sm text-slate-500">
            Aggregated insights across {stats.total} logged prediction(s).
          </p>
        </div>
        <button className="btn-ghost" onClick={load}>
          <RefreshCw className="h-4 w-4" />
          Refresh
        </button>
      </header>

      {error && (
        <div className="card mb-6 border-red-200 bg-red-50 p-4 text-sm text-red-700">
          {error}
        </div>
      )}

      {stats.total === 0 ? (
        <div className="card p-10 text-center text-sm text-slate-400">
          No predictions logged yet. Run a single prediction or upload a CSV to
          populate the dashboard.
        </div>
      ) : (
        <>
          <div className="mb-6 grid gap-4 sm:grid-cols-3">
            <StatCard icon={Users} label="Total Predictions" value={stats.total} />
            <StatCard
              icon={AlertTriangle}
              label="High-Risk Customers"
              value={stats.high}
              accent="red"
            />
            <StatCard
              icon={Percent}
              label="Avg Churn Probability"
              value={`${(stats.avg * 100).toFixed(1)}%`}
              accent="amber"
            />
          </div>

          <div className="grid gap-6 lg:grid-cols-3">
            {/* Trend line */}
            <div className="card p-5 lg:col-span-2">
              <h3 className="mb-4 font-semibold text-slate-800">
                Average Churn Probability Over Time
              </h3>
              <div className="h-72">
                <ResponsiveContainer width="100%" height="100%">
                  <LineChart data={trend}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#f1f5f9" />
                    <XAxis dataKey="day" tick={{ fontSize: 12 }} />
                    <YAxis unit="%" tick={{ fontSize: 12 }} />
                    <Tooltip />
                    <Line
                      type="monotone"
                      dataKey="avgChurn"
                      name="Avg churn %"
                      stroke="#4f46e5"
                      strokeWidth={2.5}
                      dot={{ r: 3 }}
                    />
                  </LineChart>
                </ResponsiveContainer>
              </div>
            </div>

            {/* Risk distribution pie */}
            <div className="card p-5">
              <h3 className="mb-4 font-semibold text-slate-800">
                Risk Distribution
              </h3>
              <div className="h-72">
                <ResponsiveContainer width="100%" height="100%">
                  <PieChart>
                    <Pie
                      data={riskDistribution}
                      dataKey="value"
                      nameKey="name"
                      innerRadius={55}
                      outerRadius={90}
                      paddingAngle={3}
                    >
                      {riskDistribution.map((entry) => (
                        <Cell key={entry.name} fill={RISK_COLORS[entry.name]} />
                      ))}
                    </Pie>
                    <Tooltip />
                    <Legend />
                  </PieChart>
                </ResponsiveContainer>
              </div>
            </div>

            {/* Churn rate by contract */}
            <div className="card p-5 lg:col-span-3">
              <h3 className="mb-4 font-semibold text-slate-800">
                Churn Rate by Contract Type
              </h3>
              <div className="h-72">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={byContract}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#f1f5f9" />
                    <XAxis dataKey="contract" tick={{ fontSize: 12 }} />
                    <YAxis unit="%" tick={{ fontSize: 12 }} />
                    <Tooltip />
                    <Bar
                      dataKey="churnRate"
                      name="Churn rate %"
                      fill="#6366f1"
                      radius={[6, 6, 0, 0]}
                    />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </div>
          </div>
        </>
      )}
    </div>
  );
}

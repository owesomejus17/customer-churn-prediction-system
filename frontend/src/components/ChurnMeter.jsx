import { RadialBarChart, RadialBar, PolarAngleAxis, ResponsiveContainer } from "recharts";
import { riskTheme, pct } from "../utils/format";

/**
 * Visual churn-probability gauge. Color shifts Green → Yellow → Red with risk.
 */
export default function ChurnMeter({ probability, riskLevel }) {
  const theme = riskTheme(riskLevel);
  const value = Math.round((probability ?? 0) * 100);
  const data = [{ name: "churn", value }];

  return (
    <div className="relative flex flex-col items-center">
      <div className="h-52 w-52">
        <ResponsiveContainer width="100%" height="100%">
          <RadialBarChart
            innerRadius="72%"
            outerRadius="100%"
            barSize={18}
            data={data}
            startAngle={220}
            endAngle={-40}
          >
            <PolarAngleAxis type="number" domain={[0, 100]} tick={false} />
            <RadialBar
              background={{ fill: "#f1f5f9" }}
              dataKey="value"
              cornerRadius={12}
              fill={theme.bar}
            />
          </RadialBarChart>
        </ResponsiveContainer>
      </div>
      <div className="-mt-32 flex flex-col items-center">
        <span className={`text-4xl font-extrabold ${theme.text}`}>
          {pct(probability)}
        </span>
        <span className="mt-1 text-xs font-medium uppercase tracking-wide text-slate-400">
          Churn Probability
        </span>
      </div>
    </div>
  );
}

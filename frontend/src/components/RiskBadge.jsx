import { riskTheme } from "../utils/format";

export default function RiskBadge({ riskLevel }) {
  const t = riskTheme(riskLevel);
  return (
    <span
      className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold ${t.chip}`}
    >
      {t.label}
    </span>
  );
}

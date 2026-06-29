/** Presentation helpers for risk levels and probabilities. */

export function riskTheme(riskLevel) {
  switch ((riskLevel || "").toUpperCase()) {
    case "HIGH":
      return {
        label: "High Risk",
        text: "text-red-700",
        bg: "bg-red-50",
        ring: "ring-red-200",
        bar: "#ef4444",
        chip: "bg-red-100 text-red-700",
      };
    case "MEDIUM":
      return {
        label: "Medium Risk",
        text: "text-amber-700",
        bg: "bg-amber-50",
        ring: "ring-amber-200",
        bar: "#f59e0b",
        chip: "bg-amber-100 text-amber-700",
      };
    default:
      return {
        label: "Low Risk",
        text: "text-emerald-700",
        bg: "bg-emerald-50",
        ring: "ring-emerald-200",
        bar: "#10b981",
        chip: "bg-emerald-100 text-emerald-700",
      };
  }
}

export const pct = (p) =>
  p == null ? "—" : `${(p * 100).toFixed(1)}%`;

export function formatDate(iso) {
  if (!iso) return "—";
  try {
    return new Date(iso).toLocaleString(undefined, {
      month: "short",
      day: "numeric",
      hour: "2-digit",
      minute: "2-digit",
    });
  } catch {
    return iso;
  }
}

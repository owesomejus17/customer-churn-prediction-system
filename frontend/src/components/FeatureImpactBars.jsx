/**
 * Renders the model's top risk-driving features for this customer as simple
 * horizontal bars (importance is relative, so we scale to the max).
 */
export default function FeatureImpactBars({ features }) {
  if (!features?.length) return null;
  const max = Math.max(...features.map((f) => f.importance || 0)) || 1;

  return (
    <div className="card p-5">
      <h3 className="mb-3 font-semibold text-slate-800">Top Risk Drivers</h3>
      <ul className="space-y-3">
        {features.map((f) => (
          <li key={f.feature}>
            <div className="mb-1 flex items-center justify-between text-sm">
              <span className="font-medium text-slate-700">{f.feature}</span>
              <span className="text-slate-400">{String(f.value)}</span>
            </div>
            <div className="h-2 w-full overflow-hidden rounded-full bg-slate-100">
              <div
                className="h-full rounded-full bg-brand-500"
                style={{ width: `${((f.importance || 0) / max) * 100}%` }}
              />
            </div>
          </li>
        ))}
      </ul>
    </div>
  );
}

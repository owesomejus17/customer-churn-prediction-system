import { useState } from "react";
import { Play, RotateCcw, AlertCircle } from "lucide-react";
import { predictSingle } from "../api/predictions";
import { FIELD_GROUPS, DEFAULT_PROFILE, normalizeProfile } from "../utils/fields";
import ChurnMeter from "../components/ChurnMeter";
import AIInsightsCard from "../components/AIInsightsCard";
import FeatureImpactBars from "../components/FeatureImpactBars";
import RiskBadge from "../components/RiskBadge";
import Spinner from "../components/Spinner";

function Field({ field, value, onChange }) {
  if (field.type === "select") {
    return (
      <div>
        <label className="label">{field.label}</label>
        <select
          className="input"
          value={value}
          onChange={(e) => onChange(field.name, e.target.value)}
        >
          {field.options.map((opt) => {
            const val = typeof opt === "object" ? opt.value : opt;
            const lab = typeof opt === "object" ? opt.label : opt;
            return (
              <option key={String(val)} value={val}>
                {lab}
              </option>
            );
          })}
        </select>
      </div>
    );
  }
  return (
    <div>
      <label className="label">{field.label}</label>
      <input
        className="input"
        type={field.type}
        step={field.step}
        value={value ?? ""}
        onChange={(e) => onChange(field.name, e.target.value)}
      />
    </div>
  );
}

export default function SinglePrediction() {
  const [form, setForm] = useState(DEFAULT_PROFILE);
  const [result, setResult] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const update = (name, value) => setForm((f) => ({ ...f, [name]: value }));

  const reset = () => {
    setForm(DEFAULT_PROFILE);
    setResult(null);
    setError(null);
  };

  const submit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError(null);
    setResult(null);
    try {
      const data = await predictSingle(normalizeProfile(form));
      setResult(data);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div>
      <header className="mb-6">
        <h1 className="text-2xl font-bold text-slate-800">Single Prediction</h1>
        <p className="text-sm text-slate-500">
          Enter a customer profile to estimate churn risk and get an AI-generated
          retention strategy.
        </p>
      </header>

      <div className="grid gap-6 lg:grid-cols-5">
        {/* Form */}
        <form onSubmit={submit} className="card space-y-6 p-6 lg:col-span-3">
          {FIELD_GROUPS.map((group) => (
            <fieldset key={group.title}>
              <legend className="mb-3 text-sm font-semibold uppercase tracking-wide text-slate-400">
                {group.title}
              </legend>
              <div className="grid gap-4 sm:grid-cols-2">
                {group.fields.map((field) => (
                  <Field
                    key={field.name}
                    field={field}
                    value={form[field.name]}
                    onChange={update}
                  />
                ))}
              </div>
            </fieldset>
          ))}

          <div className="flex items-center gap-3 border-t border-slate-100 pt-4">
            <button type="submit" className="btn-primary" disabled={loading}>
              {loading ? <Spinner /> : <Play className="h-4 w-4" />}
              {loading ? "Predicting…" : "Predict Churn"}
            </button>
            <button type="button" className="btn-ghost" onClick={reset}>
              <RotateCcw className="h-4 w-4" />
              Reset
            </button>
          </div>

          {loading && (
            <p className="text-xs text-slate-400">
              Scoring the model and (if at-risk) generating the AI explanation —
              the first Ollama call can take a few seconds.
            </p>
          )}
        </form>

        {/* Result panel */}
        <div className="space-y-6 lg:col-span-2">
          {error && (
            <div className="card flex items-start gap-3 border-red-200 bg-red-50 p-4 text-sm text-red-700">
              <AlertCircle className="mt-0.5 h-5 w-5 shrink-0" />
              <div>
                <p className="font-semibold">Prediction failed</p>
                <p>{error}</p>
              </div>
            </div>
          )}

          {!result && !error && (
            <div className="card flex h-full min-h-[280px] flex-col items-center justify-center p-8 text-center">
              <p className="text-sm text-slate-400">
                Submit the form to see the churn probability, risk level, and AI
                insights here.
              </p>
            </div>
          )}

          {result && (
            <>
              <div className="card flex flex-col items-center p-6">
                <ChurnMeter
                  probability={result.churnProbability}
                  riskLevel={result.riskLevel}
                />
                <div className="mt-2 flex items-center gap-2">
                  <RiskBadge riskLevel={result.riskLevel} />
                  <span className="text-sm text-slate-500">
                    {result.churnPrediction ? "Likely to churn" : "Likely to stay"}
                  </span>
                </div>
              </div>

              <FeatureImpactBars features={result.topFeatures} />
              <AIInsightsCard insight={result} />
            </>
          )}
        </div>
      </div>
    </div>
  );
}

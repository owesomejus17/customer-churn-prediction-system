import { useState, useCallback } from "react";
import { useDropzone } from "react-dropzone";
import { UploadCloud, FileText, X, AlertCircle, CheckCircle2 } from "lucide-react";
import { uploadCsv } from "../api/predictions";
import { pct } from "../utils/format";
import RiskBadge from "../components/RiskBadge";
import StatCard from "../components/StatCard";
import Spinner from "../components/Spinner";

export default function BulkUpload() {
  const [file, setFile] = useState(null);
  const [result, setResult] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const onDrop = useCallback((accepted) => {
    setError(null);
    setResult(null);
    if (accepted?.length) setFile(accepted[0]);
  }, []);

  const { getRootProps, getInputProps, isDragActive } = useDropzone({
    onDrop,
    accept: { "text/csv": [".csv"] },
    maxFiles: 1,
  });

  const run = async () => {
    if (!file) return;
    setLoading(true);
    setError(null);
    try {
      const data = await uploadCsv(file);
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
        <h1 className="text-2xl font-bold text-slate-800">Bulk Upload</h1>
        <p className="text-sm text-slate-500">
          Upload a Telco-format CSV to score many customers at once.
        </p>
      </header>

      {/* Dropzone */}
      <div
        {...getRootProps()}
        className={`card flex cursor-pointer flex-col items-center justify-center border-2 border-dashed p-10 text-center transition ${
          isDragActive
            ? "border-brand-500 bg-brand-50"
            : "border-slate-300 hover:border-brand-400 hover:bg-slate-50"
        }`}
      >
        <input {...getInputProps()} />
        <UploadCloud className="mb-3 h-10 w-10 text-brand-500" />
        <p className="font-medium text-slate-700">
          {isDragActive ? "Drop the CSV here…" : "Drag & drop a CSV, or click to browse"}
        </p>
        <p className="mt-1 text-xs text-slate-400">
          Must include the standard Telco columns (gender, tenure, Contract, …)
        </p>
      </div>

      {/* Selected file */}
      {file && (
        <div className="card mt-4 flex items-center justify-between p-4">
          <div className="flex items-center gap-3">
            <FileText className="h-5 w-5 text-brand-600" />
            <div>
              <p className="text-sm font-medium text-slate-700">{file.name}</p>
              <p className="text-xs text-slate-400">
                {(file.size / 1024).toFixed(1)} KB
              </p>
            </div>
          </div>
          <div className="flex items-center gap-2">
            <button className="btn-primary" onClick={run} disabled={loading}>
              {loading ? <Spinner /> : <UploadCloud className="h-4 w-4" />}
              {loading ? "Scoring…" : "Run Predictions"}
            </button>
            <button
              className="rounded-lg p-2 text-slate-400 hover:bg-slate-100"
              onClick={() => {
                setFile(null);
                setResult(null);
              }}
            >
              <X className="h-4 w-4" />
            </button>
          </div>
        </div>
      )}

      {error && (
        <div className="card mt-4 flex items-start gap-3 border-red-200 bg-red-50 p-4 text-sm text-red-700">
          <AlertCircle className="mt-0.5 h-5 w-5 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {/* Results */}
      {result && (
        <div className="mt-6 space-y-6">
          <div className="grid gap-4 sm:grid-cols-3">
            <StatCard icon={FileText} label="Rows Processed" value={result.processed} />
            <StatCard
              icon={AlertCircle}
              label="High Risk"
              value={result.highRiskCount}
              accent="red"
            />
            <StatCard
              icon={CheckCircle2}
              label="Parse Errors"
              value={result.errors?.length ?? 0}
              accent={result.errors?.length ? "amber" : "emerald"}
            />
          </div>

          <div className="card overflow-hidden">
            <div className="border-b border-slate-100 px-5 py-3">
              <h3 className="font-semibold text-slate-800">Results</h3>
            </div>
            <div className="max-h-[480px] overflow-auto">
              <table className="w-full text-sm">
                <thead className="sticky top-0 bg-slate-50 text-left text-xs uppercase tracking-wide text-slate-400">
                  <tr>
                    <th className="px-5 py-3">Customer ID</th>
                    <th className="px-5 py-3">Churn Probability</th>
                    <th className="px-5 py-3">Prediction</th>
                    <th className="px-5 py-3">Risk</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {result.results.map((r, i) => (
                    <tr key={`${r.customerID}-${i}`} className="hover:bg-slate-50">
                      <td className="px-5 py-3 font-medium text-slate-700">
                        {r.customerID || "—"}
                      </td>
                      <td className="px-5 py-3 text-slate-600">
                        {pct(r.churnProbability)}
                      </td>
                      <td className="px-5 py-3">
                        {r.churnPrediction ? (
                          <span className="text-red-600">Churn</span>
                        ) : (
                          <span className="text-emerald-600">Retain</span>
                        )}
                      </td>
                      <td className="px-5 py-3">
                        <RiskBadge riskLevel={r.riskLevel} />
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          {result.errors?.length > 0 && (
            <div className="card border-amber-200 bg-amber-50 p-4">
              <p className="mb-2 text-sm font-semibold text-amber-800">
                {result.errors.length} row(s) skipped
              </p>
              <ul className="max-h-40 list-inside list-disc overflow-auto text-xs text-amber-700">
                {result.errors.map((e, i) => (
                  <li key={i}>{e}</li>
                ))}
              </ul>
            </div>
          )}
        </div>
      )}
    </div>
  );
}

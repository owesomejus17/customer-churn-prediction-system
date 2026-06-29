import { NavLink } from "react-router-dom";
import { Activity, UserSearch, UploadCloud, BarChart3 } from "lucide-react";

const NAV = [
  { to: "/", label: "Single Prediction", icon: UserSearch, end: true },
  { to: "/bulk", label: "Bulk Upload", icon: UploadCloud },
  { to: "/analytics", label: "Analytics", icon: BarChart3 },
];

export default function Layout({ children }) {
  return (
    <div className="flex min-h-screen">
      {/* Sidebar */}
      <aside className="hidden w-64 flex-col border-r border-slate-200 bg-white px-4 py-6 md:flex">
        <div className="mb-8 flex items-center gap-2 px-2">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-brand-600 text-white">
            <Activity className="h-5 w-5" />
          </div>
          <div>
            <p className="text-sm font-bold leading-tight text-slate-800">
              Churn Intelligence
            </p>
            <p className="text-xs text-slate-400">Retention Analytics</p>
          </div>
        </div>

        <nav className="space-y-1">
          {NAV.map(({ to, label, icon: Icon, end }) => (
            <NavLink
              key={to}
              to={to}
              end={end}
              className={({ isActive }) =>
                `flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition ${
                  isActive
                    ? "bg-brand-50 text-brand-700"
                    : "text-slate-600 hover:bg-slate-50"
                }`
              }
            >
              <Icon className="h-4 w-4" />
              {label}
            </NavLink>
          ))}
        </nav>

        <div className="mt-auto rounded-xl bg-slate-50 p-3 text-xs text-slate-400">
          Powered by Scikit-Learn + Llama 3 (Ollama)
        </div>
      </aside>

      {/* Main */}
      <div className="flex flex-1 flex-col">
        {/* Mobile top nav */}
        <header className="flex items-center gap-4 border-b border-slate-200 bg-white px-4 py-3 md:hidden">
          <Activity className="h-5 w-5 text-brand-600" />
          <span className="font-bold">Churn Intelligence</span>
          <nav className="ml-auto flex gap-3 text-sm">
            {NAV.map(({ to, label, end }) => (
              <NavLink
                key={to}
                to={to}
                end={end}
                className={({ isActive }) =>
                  isActive ? "font-semibold text-brand-700" : "text-slate-500"
                }
              >
                {label.split(" ")[0]}
              </NavLink>
            ))}
          </nav>
        </header>

        <main className="flex-1 p-6 lg:p-8">{children}</main>
      </div>
    </div>
  );
}

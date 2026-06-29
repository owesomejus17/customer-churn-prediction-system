# Frontend (Phase 3) — React + Vite + Tailwind

Modern dashboard for the Churn Prediction System.

## Views

| Route | View | What it does |
|---|---|---|
| `/` | **Single Prediction** | Customer form → churn probability gauge (Green/Yellow/Red), top risk drivers, and an "AI Insights" card with the Ollama explanation + retention strategy |
| `/bulk` | **Bulk Upload** | Drag-and-drop CSV → summary KPIs + results table (with parse-error reporting) |
| `/analytics` | **Analytics** | Recharts dashboard: churn-probability trend, risk distribution, churn rate by contract |

## Stack

React 18 · Vite 6 · Tailwind CSS 3 · Recharts · react-router-dom · axios ·
react-dropzone · lucide-react.

```
src/
  api/            axios client + endpoint wrappers
  components/     Layout, ChurnMeter, AIInsightsCard, FeatureImpactBars, …
  pages/          SinglePrediction, BulkUpload, Analytics
  utils/          form field config + formatting helpers
```

## Run

```bash
cd frontend
npm install
npm run dev        # http://localhost:5173
```

The Vite dev server **proxies `/api` to the backend at :8080** (see
`vite.config.js`), so no CORS config is needed locally. Make sure the Spring
Boot backend (and ideally the Python service) are running.

### Full local stack

```bash
# Terminal 1 — ML service
cd ml-service && uvicorn app.main:app --port 8000

# Terminal 2 — backend (H2, no Postgres needed)
cd backend && mvn spring-boot:run -Dspring-boot.run.profiles=local

# Terminal 3 — frontend
cd frontend && npm run dev
```

## Build

```bash
npm run build      # outputs to dist/
npm run preview    # serve the production build
```

## Configuration

| Var | Default | Purpose |
|---|---|---|
| `VITE_API_BASE_URL` | _(empty)_ | Backend origin. Empty = use the Vite dev proxy. Set to the deployed backend URL in production. |

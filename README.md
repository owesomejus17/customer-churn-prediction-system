# Customer Churn Prediction System

A full-stack, explainable customer-churn prediction platform built on the IBM Telco
dataset. It predicts whether a customer is likely to churn, quantifies the risk, and
uses a local LLM to generate plain-English explanations and retention recommendations.

The system is split into three independently runnable services:

| Layer | Tech | Responsibility |
|-------|------|----------------|
| **ml-service** | Python · FastAPI · scikit-learn · Ollama | Trains the model, serves predictions, generates AI explanations |
| **backend** | Java 21 · Spring Boot 3.4 · Maven | API gateway, CSV bulk parsing, persistence, prediction history |
| **frontend** | React 18 · Vite 6 · Tailwind 3 · Recharts | UI for single/bulk predictions and analytics |

---

## Architecture

```
                 ┌──────────────────────────────────────────────┐
                 │  Frontend (React + Vite)        :5173          │
                 │  /  single  ·  /bulk  ·  /analytics            │
                 └───────────────┬──────────────────────────────┘
                                 │  /api/predictions/*  (proxied)
                 ┌───────────────▼──────────────────────────────┐
                 │  Backend (Spring Boot)          :8080          │
                 │  • parses uploaded CSVs (Apache Commons CSV)   │
                 │  • persists every prediction (H2 / Postgres)   │
                 └───────────────┬──────────────────────────────┘
                                 │  /predict · /predict-batch
                 ┌───────────────▼──────────────────────────────┐
                 │  ML Service (FastAPI)           :8000          │
                 │  • sklearn Pipeline → churn probability        │
                 │  • Ollama (llama3) → AI insight (advisory)     │
                 └───────────────────────────────────────────────┘
```

**Design notes**

- The entire scikit-learn `Pipeline` (imputer + scaler + one-hot encoder +
  RandomForest) is pickled as a single `model.pkl`, so the preprocessing used at
  serve time always matches training (no train/serve skew).
- The LLM is **advisory only**. If Ollama is unavailable, `explain.py` falls back to
  a deterministic, rule-based insight. `/predict` never fails because of the LLM; an
  `aiGenerated` flag tells the UI which path was used.
- Bulk uploads are parsed by **Spring** (not the browser), which then POSTs the rows
  to the Python `/predict-batch` endpoint. Batch prediction skips the LLM for speed;
  insights are generated on demand for single predictions.

---

## Prerequisites

- **Python** 3.11+
- **Java** 21 and **Maven**
- **Node.js** 18+
- **[Ollama](https://ollama.com)** with the `llama3` model pulled (optional — the
  system degrades gracefully without it):
  ```bash
  ollama pull llama3
  ```

---

## Running locally

Start each service in its own terminal. There is no Docker setup — everything runs
directly on the host.

### 1. ML service (`:8000`)

```bash
cd ml-service
pip install -r requirements.txt
python -m app.train          # trains the pipeline → models/model.pkl (run once)
uvicorn app.main:app --reload --port 8000
```

### 2. Backend (`:8080`)

```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

The `local` profile uses an in-memory **H2** database, so no PostgreSQL is required.

### 3. Frontend (`:5173`)

```bash
cd frontend
npm install
npm run dev
```

Then open **http://localhost:5173**. The Vite dev server proxies `/api` to the backend
on `:8080`, so no CORS configuration is needed for local development.

---

## Key endpoints

**ML service (FastAPI)**

| Method | Path | Description |
|--------|------|-------------|
| `GET`  | `/health` | Liveness check |
| `POST` | `/predict` | Single prediction + AI insight |
| `POST` | `/predict-batch` | Batch predictions (no LLM) |

**Backend (Spring Boot, base `/api/predictions`)**

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/single` | Predict for one customer profile |
| `POST` | `/upload` | Upload a CSV for bulk prediction |
| `GET`  | `/history` | Stored prediction history |
| `GET`  | `/health` | Liveness check |

---

## Frontend pages

- **`/` — Single Prediction:** a customer form rendering a churn gauge
  (`ChurnMeter`), per-feature impact bars, and an AI insights card.
- **`/bulk` — Bulk Upload:** drag-and-drop CSV upload with a results table.
- **`/analytics`:** churn trend line, risk-distribution pie, and churn-by-contract bar
  charts.

---

## Configuration

| Service | Variable | Purpose |
|---------|----------|---------|
| frontend | `VITE_API_BASE_URL` | Override the backend base URL (defaults to the dev proxy) |
| backend  | Spring profile `local` | Use H2 instead of PostgreSQL |

---

## Project layout

```
customer-churn-prediction-system/
├── ml-service/      FastAPI ML + GenAI service  (see ml-service/README.md)
├── backend/         Spring Boot API gateway      (see backend/README.md)
└── frontend/        React + Vite SPA             (see frontend/README.md)
```

Each subdirectory has its own README with service-specific details.

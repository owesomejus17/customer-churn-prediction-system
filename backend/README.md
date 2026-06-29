# Backend (Phase 2) — Spring Boot

REST API + persistence layer. Orchestrates the Python ML service and logs every
prediction (including the GenAI insights) to PostgreSQL.

## Architecture (controller → service → repository)

```
controller/PredictionController   REST endpoints (thin)
service/PredictionService         orchestration + persistence
service/CsvParserService          multipart CSV → CustomerProfileDto rows
client/PythonClientService        WebClient calls to FastAPI (/predict, /predict-batch)
repository/CustomerPredictionRepository   Spring Data JPA
entity/CustomerPrediction         history table (incl. ai_explanation, ai_recommendation)
dto/                              API contracts + Python-response mappings
config/                          WebClient, CORS
exception/GlobalExceptionHandler  consistent JSON error envelopes
```

## Endpoints

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/predictions/single` | Score one customer, persist full AI breakdown |
| POST | `/api/predictions/upload` | Multipart CSV → batch score + persist |
| GET  | `/api/predictions/history?limit=50` | Recent prediction logs |
| GET  | `/api/predictions/health` | Liveness probe |

## Run it

**Option A — with PostgreSQL (production-like):**

```bash
# Start Postgres (Docker example)
docker run --name churn-pg -e POSTGRES_DB=churndb \
  -e POSTGRES_USER=churn -e POSTGRES_PASSWORD=churn \
  -p 5432:5432 -d postgres:16

cd backend
mvn spring-boot:run
```

**Option B — zero-setup with in-memory H2 (great for demos):**

```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=local
# H2 console: http://localhost:8080/h2-console  (JDBC: jdbc:h2:mem:churndb)
```

Backend listens on **:8080**. It expects the Python service on **:8000**
(override with `PYTHON_SERVICE_URL`).

## Configuration (env vars)

| Var | Default | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/churndb` | Datasource URL |
| `DB_USERNAME` / `DB_PASSWORD` | `churn` / `churn` | DB creds |
| `PYTHON_SERVICE_URL` | `http://localhost:8000` | FastAPI base URL |
| `PYTHON_SERVICE_TIMEOUT` | `90` | Client timeout (s); > Ollama's 60s |
| `CORS_ORIGINS` | `http://localhost:5173,http://localhost:3000` | Allowed frontend origins |

## Tests

```bash
mvn test
```

Tests run against H2 with the Python client mocked — no Postgres or FastAPI
needed.

## Try it (with both services running)

```bash
curl -X POST http://localhost:8080/api/predictions/single \
  -H "Content-Type: application/json" \
  -d '{"customerID":"7590-VHVEG","gender":"Female","SeniorCitizen":0,"Partner":"Yes","Dependents":"No","tenure":2,"PhoneService":"Yes","MultipleLines":"No","InternetService":"Fiber optic","OnlineSecurity":"No","OnlineBackup":"No","DeviceProtection":"No","TechSupport":"No","StreamingTV":"Yes","StreamingMovies":"Yes","Contract":"Month-to-month","PaperlessBilling":"Yes","PaymentMethod":"Electronic check","MonthlyCharges":89.10,"TotalCharges":178.20}'

curl -X POST http://localhost:8080/api/predictions/upload -F "file=@customers.csv"

curl http://localhost:8080/api/predictions/history?limit=20
```

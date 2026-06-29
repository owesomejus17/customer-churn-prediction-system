# ML & GenAI Microservice (Phase 1)

Scikit-Learn churn scoring + Ollama-powered explainability, served over FastAPI.

```
app/
  config.py         # env-driven settings
  schemas.py        # Pydantic request/response contracts
  preprocessing.py  # clean TotalCharges, impute, scale, one-hot encode
  train.py          # trains RandomForest pipeline → models/model.pkl
  predictor.py      # loads artifacts, runs inference, maps feature importances
  explain.py        # Ollama REST integration (with graceful fallback)
  main.py           # FastAPI routes: /health /predict /predict-batch
```

## 1. Prerequisites

- Python 3.11+
- [Ollama](https://ollama.com/download) installed and running

### Install & start the local LLM

```bash
# 1. Install Ollama (mac/linux). On Windows use the installer from ollama.com.
curl -fsSL https://ollama.com/install.sh | sh

# 2. Pull a model (llama3 ≈ 4.7GB; mistral is a lighter alternative)
ollama pull llama3
# ollama pull mistral

# 3. Ollama serves automatically on http://localhost:11434
#    Verify:
ollama list
curl http://localhost:11434/api/tags
```

> No GPU? `mistral` or `llama3` run on CPU but slower — bump
> `CHURN_OLLAMA_TIMEOUT_SECONDS`. The service still works if Ollama is **off**:
> it falls back to a deterministic rule-based explanation.

## 2. Get the dataset

Download the **IBM Telco Customer Churn** CSV (Kaggle: *blastchar/telco-customer-churn*)
and save it as:

```
ml-service/data/telco_churn.csv
```

## 3. Setup & train

```bash
cd ml-service
python -m venv .venv && source .venv/bin/activate   # Windows: .venv\Scripts\activate
pip install -r requirements.txt
cp .env.example .env

# Train the model (writes models/model.pkl + models/metadata.json)
python -m app.train
```

## 4. Run the API

```bash
uvicorn app.main:app --reload --port 8000
```

Interactive docs: <http://localhost:8000/docs>

## 5. Try it

```bash
# Single prediction (triggers Ollama if probability > threshold)
curl -X POST http://localhost:8000/predict \
  -H "Content-Type: application/json" \
  -d @- <<'JSON'
{
  "customerID": "7590-VHVEG", "gender": "Female", "SeniorCitizen": 0,
  "Partner": "Yes", "Dependents": "No", "tenure": 2, "PhoneService": "Yes",
  "MultipleLines": "No", "InternetService": "Fiber optic", "OnlineSecurity": "No",
  "OnlineBackup": "No", "DeviceProtection": "No", "TechSupport": "No",
  "StreamingTV": "Yes", "StreamingMovies": "Yes", "Contract": "Month-to-month",
  "PaperlessBilling": "Yes", "PaymentMethod": "Electronic check",
  "MonthlyCharges": 89.10, "TotalCharges": 178.20
}
JSON
```

Example response (truncated):

```json
{
  "customerID": "7590-VHVEG",
  "churn_probability": 0.78,
  "churn_prediction": true,
  "risk_level": "High",
  "top_features": [
    {"feature": "Contract", "value": "Month-to-month", "importance": 0.14},
    {"feature": "tenure", "value": 2, "importance": 0.12}
  ],
  "ai_insight": {
    "reason": "This customer is on a month-to-month contract with only 2 months tenure and high monthly charges...",
    "recommendation": "Offer a 15% discount to switch to a one-year contract plus free Tech Support for 3 months.",
    "generated": true,
    "model": "llama3"
  }
}
```

## 6. Tests

```bash
pytest -q
```

## Configuration

All settings are env vars prefixed `CHURN_` (see `.env.example`). Key ones:

| Variable | Default | Purpose |
|---|---|---|
| `CHURN_OLLAMA_MODEL` | `llama3` | Local model name |
| `CHURN_OLLAMA_TIMEOUT_SECONDS` | `60` | LLM call timeout |
| `CHURN_CHURN_THRESHOLD` | `0.5` | Prob above which churn=true & XAI fires |
| `CHURN_ENABLE_EXPLANATIONS` | `true` | Global LLM kill-switch |

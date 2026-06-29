"""
Smoke tests for the inference + parsing layers.

These run without Ollama and (mostly) without a trained model. The endpoint
test is skipped automatically if model.pkl hasn't been built yet.
"""
from __future__ import annotations

import pytest
from fastapi.testclient import TestClient

from app.config import get_settings
from app.explain import _parse_llm_json, _rule_based_fallback
from app.main import app
from app.schemas import FeatureImpact

client = TestClient(app)

SAMPLE = {
    "customerID": "TEST-0001",
    "gender": "Female",
    "SeniorCitizen": 0,
    "Partner": "Yes",
    "Dependents": "No",
    "tenure": 2,
    "PhoneService": "Yes",
    "MultipleLines": "No",
    "InternetService": "Fiber optic",
    "OnlineSecurity": "No",
    "OnlineBackup": "No",
    "DeviceProtection": "No",
    "TechSupport": "No",
    "StreamingTV": "Yes",
    "StreamingMovies": "Yes",
    "Contract": "Month-to-month",
    "PaperlessBilling": "Yes",
    "PaymentMethod": "Electronic check",
    "MonthlyCharges": 89.10,
    "TotalCharges": 178.20,
}


def test_health_ok():
    resp = client.get("/health")
    assert resp.status_code == 200
    assert "model_loaded" in resp.json()


def test_parse_llm_json_handles_fenced_output():
    raw = '```json\n{"reason": "r", "recommendation": "rec"}\n```'
    parsed = _parse_llm_json(raw)
    assert parsed == {"reason": "r", "recommendation": "rec"}


def test_parse_llm_json_rejects_garbage():
    assert _parse_llm_json("not json at all") is None


def test_rule_based_fallback_is_actionable():
    feats = [FeatureImpact(feature="Contract", value="Month-to-month", importance=0.3)]
    insight = _rule_based_fallback(0.82, SAMPLE, feats)
    assert insight.generated is False
    assert "discount" in insight.recommendation.lower()


@pytest.mark.skipif(
    not get_settings().model_path.exists(),
    reason="model.pkl not built — run `python -m app.train` first",
)
def test_predict_endpoint():
    resp = client.post("/predict", json=SAMPLE)
    assert resp.status_code == 200
    body = resp.json()
    assert 0.0 <= body["churn_probability"] <= 1.0
    assert body["risk_level"] in {"Low", "Medium", "High"}

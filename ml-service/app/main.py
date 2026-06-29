"""
FastAPI application — the public surface of the ML & GenAI microservice.

Routes:
  GET  /health         – liveness + readiness (model loaded? ollama on?)
  POST /predict        – single customer: probability + (conditional) AI insight
  POST /predict-batch  – many customers: probabilities + risk flags (no LLM)

Run locally:
  uvicorn app.main:app --reload --port 8000
"""
from __future__ import annotations

import logging

from fastapi import FastAPI, HTTPException, status
from fastapi.middleware.cors import CORSMiddleware

from app.config import get_settings
from app.explain import generate_explanation
from app.predictor import ModelNotLoadedError, get_predictor
from app.schemas import (
    AIInsight,
    BatchPredictionItem,
    BatchPredictionResponse,
    CustomerProfile,
    HealthResponse,
    PredictionResponse,
)

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")
logger = logging.getLogger(__name__)

settings = get_settings()

app = FastAPI(
    title="Customer Churn Prediction & GenAI Service",
    description="Scikit-Learn churn scoring with Ollama-powered explainability.",
    version="1.0.0",
)

# Allow the Spring Boot backend (and local React dev) to call us.
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],  # tighten to known origins in production
    allow_methods=["*"],
    allow_headers=["*"],
)


@app.get("/health", response_model=HealthResponse, tags=["meta"])
def health() -> HealthResponse:
    predictor = get_predictor()
    return HealthResponse(
        status="ok" if predictor.is_ready else "degraded",
        model_loaded=predictor.is_ready,
        ollama_enabled=settings.enable_explanations,
    )


@app.post("/predict", response_model=PredictionResponse, tags=["prediction"])
async def predict(customer: CustomerProfile) -> PredictionResponse:
    """
    Score one customer. If churn probability exceeds the configured threshold,
    we synchronously enrich the response with an Ollama-generated explanation
    and retention recommendation.
    """
    predictor = get_predictor()
    profile = customer.model_dump()

    try:
        probability = predictor.predict_proba([profile])[0]
    except ModelNotLoadedError as exc:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE, detail=str(exc)
        ) from exc
    except ValueError as exc:  # missing/invalid feature columns
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY, detail=str(exc)
        ) from exc

    top_features = predictor.top_features_for(profile)
    is_churn = probability >= settings.churn_threshold

    ai_insight: AIInsight | None = None
    if is_churn:
        ai_insight = await generate_explanation(
            settings, probability, profile, top_features
        )

    return PredictionResponse(
        customerID=customer.customerID,
        churn_probability=round(probability, 4),
        churn_prediction=is_churn,
        risk_level=predictor.risk_level(probability),
        top_features=top_features,
        ai_insight=ai_insight,
    )


@app.post(
    "/predict-batch", response_model=BatchPredictionResponse, tags=["prediction"]
)
def predict_batch(customers: list[CustomerProfile]) -> BatchPredictionResponse:
    """
    Score many customers efficiently in a single vectorized call.

    The LLM is intentionally skipped here — explanations are expensive and the
    batch path feeds dashboards/tables. Generate insights on-demand per row via
    /predict when a user drills into a specific high-risk customer.
    """
    if not customers:
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail="Request body must contain at least one customer.",
        )

    predictor = get_predictor()
    profiles = [c.model_dump() for c in customers]

    try:
        probabilities = predictor.predict_proba(profiles)
    except ModelNotLoadedError as exc:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE, detail=str(exc)
        ) from exc
    except ValueError as exc:
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY, detail=str(exc)
        ) from exc

    results: list[BatchPredictionItem] = []
    high_risk = 0
    for customer, prob in zip(customers, probabilities):
        is_churn = prob >= settings.churn_threshold
        level = predictor.risk_level(prob)
        if level == "High":
            high_risk += 1
        results.append(
            BatchPredictionItem(
                customerID=customer.customerID,
                churn_probability=round(prob, 4),
                churn_prediction=is_churn,
                risk_level=level,
            )
        )

    return BatchPredictionResponse(
        count=len(results), high_risk_count=high_risk, results=results
    )

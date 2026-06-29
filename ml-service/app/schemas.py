"""
Pydantic models = the API contract.

`CustomerProfile` mirrors the raw columns of the IBM Telco dataset (minus the
target). Using strict typed enums where the dataset is categorical gives us
free request validation and self-documenting OpenAPI docs at /docs.
"""
from __future__ import annotations

from typing import List, Literal, Optional

from pydantic import BaseModel, Field

# Reusable literal aliases matching the Telco dataset's allowed values -------
YesNo = Literal["Yes", "No"]
InternetDep = Literal["Yes", "No", "No internet service"]
PhoneDep = Literal["Yes", "No", "No phone service"]


class CustomerProfile(BaseModel):
    """A single customer's raw features (as they appear in the dataset)."""

    gender: Literal["Male", "Female"]
    SeniorCitizen: Literal[0, 1]
    Partner: YesNo
    Dependents: YesNo
    tenure: int = Field(..., ge=0, le=120, description="Months with the company")
    PhoneService: YesNo
    MultipleLines: PhoneDep
    InternetService: Literal["DSL", "Fiber optic", "No"]
    OnlineSecurity: InternetDep
    OnlineBackup: InternetDep
    DeviceProtection: InternetDep
    TechSupport: InternetDep
    StreamingTV: InternetDep
    StreamingMovies: InternetDep
    Contract: Literal["Month-to-month", "One year", "Two year"]
    PaperlessBilling: YesNo
    PaymentMethod: Literal[
        "Electronic check",
        "Mailed check",
        "Bank transfer (automatic)",
        "Credit card (automatic)",
    ]
    MonthlyCharges: float = Field(..., ge=0)
    TotalCharges: float = Field(..., ge=0)

    # An optional client-supplied id so callers can correlate batch rows.
    customerID: Optional[str] = None

    model_config = {
        "json_schema_extra": {
            "example": {
                "customerID": "7590-VHVEG",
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
        }
    }


class FeatureImpact(BaseModel):
    """A single high-impact feature surfaced to the user / LLM."""

    feature: str
    value: object
    importance: float = Field(..., description="Global model importance [0-1]")


class AIInsight(BaseModel):
    """The Ollama-generated explainability payload."""

    reason: str
    recommendation: str
    generated: bool = Field(
        ..., description="False when the LLM was skipped or failed (fallback used)"
    )
    model: Optional[str] = None


class PredictionResponse(BaseModel):
    customerID: Optional[str] = None
    churn_probability: float = Field(..., ge=0, le=1)
    churn_prediction: bool
    risk_level: Literal["Low", "Medium", "High"]
    top_features: List[FeatureImpact]
    ai_insight: Optional[AIInsight] = None


class BatchPredictionItem(BaseModel):
    customerID: Optional[str] = None
    churn_probability: float
    churn_prediction: bool
    risk_level: Literal["Low", "Medium", "High"]


class BatchPredictionResponse(BaseModel):
    count: int
    high_risk_count: int
    results: List[BatchPredictionItem]


class HealthResponse(BaseModel):
    status: str
    model_loaded: bool
    ollama_enabled: bool

"""
Inference engine.

Loads the pickled Pipeline + metadata exactly once (lazy singleton) and exposes
small, pure functions for single and batch scoring. Keeping this separate from
FastAPI makes it trivially unit-testable without spinning up the server.
"""
from __future__ import annotations

import json
import logging
from functools import lru_cache
from typing import Any

import joblib
import pandas as pd

from app.config import Settings, get_settings
from app.preprocessing import prepare_features
from app.schemas import FeatureImpact

logger = logging.getLogger(__name__)


class ModelNotLoadedError(RuntimeError):
    """Raised when inference is attempted before the model is trained/available."""


class ChurnPredictor:
    """Wraps the fitted pipeline and feature-importance metadata."""

    def __init__(self, settings: Settings):
        self._settings = settings
        self._pipeline = None
        self._importances: dict[str, float] = {}
        self._load()

    # --- lifecycle -------------------------------------------------------
    def _load(self) -> None:
        if not self._settings.model_path.exists():
            logger.error(
                "Model artifact missing at %s. Run `python -m app.train` first.",
                self._settings.model_path,
            )
            return
        self._pipeline = joblib.load(self._settings.model_path)
        if self._settings.metadata_path.exists():
            meta = json.loads(self._settings.metadata_path.read_text())
            self._importances = meta.get("feature_importances", {})
        logger.info("Loaded churn model from %s", self._settings.model_path)

    @property
    def is_ready(self) -> bool:
        return self._pipeline is not None

    # --- scoring ---------------------------------------------------------
    def _to_frame(self, profiles: list[dict[str, Any]]) -> pd.DataFrame:
        return prepare_features(pd.DataFrame(profiles))

    def predict_proba(self, profiles: list[dict[str, Any]]) -> list[float]:
        if not self.is_ready:
            raise ModelNotLoadedError("Model not loaded — train it first.")
        frame = self._to_frame(profiles)
        return self._pipeline.predict_proba(frame)[:, 1].tolist()

    def top_features_for(
        self, profile: dict[str, Any], k: int = 5
    ) -> list[FeatureImpact]:
        """
        Surface the customer's values for the globally most-important raw
        features. We map encoded importances (e.g. "Contract_Month-to-month")
        back to the raw column ("Contract") and keep the customer's actual value.
        """
        raw_scores: dict[str, float] = {}
        for encoded_name, score in self._importances.items():
            raw = self._raw_column_of(encoded_name, profile)
            if raw is not None:
                raw_scores[raw] = max(raw_scores.get(raw, 0.0), score)

        ranked = sorted(raw_scores.items(), key=lambda kv: kv[1], reverse=True)
        out: list[FeatureImpact] = []
        for raw_col, score in ranked[:k]:
            out.append(
                FeatureImpact(
                    feature=raw_col,
                    value=profile.get(raw_col),
                    importance=round(score, 4),
                )
            )
        return out

    @staticmethod
    def _raw_column_of(encoded_name: str, profile: dict[str, Any]) -> str | None:
        """Resolve an encoded feature name to its originating raw column."""
        if encoded_name in profile:          # numeric features pass through
            return encoded_name
        # One-hot names look like "Contract_Month-to-month"; match longest prefix.
        for raw_col in profile:
            if encoded_name.startswith(f"{raw_col}_"):
                return raw_col
        return None

    def risk_level(self, probability: float) -> str:
        if probability >= 0.7:
            return "High"
        if probability >= self._settings.churn_threshold:
            return "Medium"
        return "Low"


@lru_cache
def get_predictor() -> ChurnPredictor:
    """Cached singleton — loaded once per process."""
    return ChurnPredictor(get_settings())

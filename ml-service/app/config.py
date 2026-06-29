"""
Centralized configuration for the ML & GenAI microservice.

All tunables are environment-driven (see .env.example) so the same image
runs unchanged across local / docker / CI without code edits.
"""
from __future__ import annotations

from functools import lru_cache
from pathlib import Path

from pydantic_settings import BaseSettings, SettingsConfigDict

# Project paths -------------------------------------------------------------
BASE_DIR = Path(__file__).resolve().parent.parent          # .../ml-service
DATA_DIR = BASE_DIR / "data"
MODELS_DIR = BASE_DIR / "models"


class Settings(BaseSettings):
    """Runtime settings, overridable via environment variables / .env."""

    # --- Artifacts -------------------------------------------------------
    model_path: Path = MODELS_DIR / "model.pkl"
    metadata_path: Path = MODELS_DIR / "metadata.json"
    dataset_path: Path = DATA_DIR / "telco_churn.csv"

    # --- Modelling -------------------------------------------------------
    target_column: str = "Churn"
    id_column: str = "customerID"
    churn_threshold: float = 0.5          # prob above which we trigger XAI
    random_state: int = 42
    test_size: float = 0.2

    # --- Ollama (GenAI / XAI) -------------------------------------------
    ollama_base_url: str = "http://localhost:11434"
    ollama_model: str = "llama3"
    ollama_timeout_seconds: float = 60.0
    ollama_temperature: float = 0.2       # low → factual, deterministic-ish
    enable_explanations: bool = True      # global kill-switch for the LLM

    model_config = SettingsConfigDict(
        env_file=".env",
        env_prefix="CHURN_",
        extra="ignore",
        protected_namespaces=(),          # allow fields starting with "model_"
    )


@lru_cache
def get_settings() -> Settings:
    """Cached accessor so settings are parsed exactly once per process."""
    return Settings()

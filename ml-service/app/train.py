"""
Training entrypoint.

Run:   python -m app.train

Loads the Telco CSV, builds a (preprocessor → RandomForest) Pipeline,
evaluates it on a hold-out split, and persists:
  * models/model.pkl     -> the fitted Pipeline (transforms + estimator)
  * models/metadata.json -> feature importances, metrics, schema info

We persist the whole Pipeline rather than a bare model so inference never
has to re-implement preprocessing.
"""
from __future__ import annotations

import json
import logging

import joblib
import numpy as np
import pandas as pd
from sklearn.ensemble import RandomForestClassifier
from sklearn.metrics import (
    classification_report,
    confusion_matrix,
    roc_auc_score,
)
from sklearn.model_selection import train_test_split
from sklearn.pipeline import Pipeline

from app.config import get_settings
from app.preprocessing import (
    ALL_FEATURES,
    build_preprocessor,
    clean_total_charges,
    prepare_features,
)

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")
logger = logging.getLogger(__name__)


def load_dataset(settings) -> tuple[pd.DataFrame, pd.Series]:
    """Read the CSV and split into feature frame X and binary target y."""
    if not settings.dataset_path.exists():
        raise FileNotFoundError(
            f"Dataset not found at {settings.dataset_path}. "
            "Download the IBM Telco Customer Churn CSV and place it there "
            "(see ml-service/README.md)."
        )

    df = pd.read_csv(settings.dataset_path)
    df = clean_total_charges(df)

    if settings.target_column not in df.columns:
        raise ValueError(f"Target column '{settings.target_column}' missing from CSV.")

    # Map "Yes"/"No" target → 1/0.
    y = df[settings.target_column].map({"Yes": 1, "No": 0}).astype(int)
    X = prepare_features(df)
    logger.info("Loaded %d rows | churn rate = %.1f%%", len(df), 100 * y.mean())
    return X, y


def build_pipeline(settings) -> Pipeline:
    return Pipeline(
        steps=[
            ("preprocessor", build_preprocessor()),
            (
                "classifier",
                RandomForestClassifier(
                    n_estimators=300,
                    max_depth=None,
                    min_samples_leaf=2,
                    class_weight="balanced",  # churn is imbalanced (~27%)
                    n_jobs=-1,
                    random_state=settings.random_state,
                ),
            ),
        ]
    )


def extract_feature_importances(pipeline: Pipeline) -> dict[str, float]:
    """
    Map RandomForest importances back to human-readable (encoded) feature names.
    Returns a {feature_name: importance} dict sorted descending.
    """
    preprocessor = pipeline.named_steps["preprocessor"]
    classifier = pipeline.named_steps["classifier"]
    names = preprocessor.get_feature_names_out()
    importances = classifier.feature_importances_
    paired = sorted(zip(names, importances), key=lambda kv: kv[1], reverse=True)
    return {name: float(imp) for name, imp in paired}


def main() -> None:
    settings = get_settings()
    settings.model_path.parent.mkdir(parents=True, exist_ok=True)

    X, y = load_dataset(settings)
    X_train, X_test, y_train, y_test = train_test_split(
        X,
        y,
        test_size=settings.test_size,
        random_state=settings.random_state,
        stratify=y,
    )

    pipeline = build_pipeline(settings)
    logger.info("Training RandomForest pipeline...")
    pipeline.fit(X_train, y_train)

    # --- Evaluation ------------------------------------------------------
    proba = pipeline.predict_proba(X_test)[:, 1]
    preds = (proba >= settings.churn_threshold).astype(int)
    auc = roc_auc_score(y_test, proba)
    report = classification_report(y_test, preds, output_dict=True)
    cm = confusion_matrix(y_test, preds).tolist()

    logger.info("ROC-AUC: %.4f", auc)
    logger.info("\n%s", classification_report(y_test, preds))

    importances = extract_feature_importances(pipeline)

    # --- Persist artifacts ----------------------------------------------
    joblib.dump(pipeline, settings.model_path)
    logger.info("Saved model pipeline → %s", settings.model_path)

    metadata = {
        "model_type": "RandomForestClassifier",
        "raw_feature_columns": ALL_FEATURES,
        "feature_importances": importances,
        "metrics": {
            "roc_auc": float(auc),
            "accuracy": report["accuracy"],
            "precision_churn": report["1"]["precision"],
            "recall_churn": report["1"]["recall"],
            "f1_churn": report["1"]["f1-score"],
            "confusion_matrix": cm,
        },
        "churn_threshold": settings.churn_threshold,
        "n_train": int(len(X_train)),
        "n_test": int(len(X_test)),
    }
    settings.metadata_path.write_text(json.dumps(metadata, indent=2))
    logger.info("Saved metadata → %s", settings.metadata_path)

    top5 = list(importances.items())[:5]
    logger.info("Top features: %s", ", ".join(f"{n} ({v:.3f})" for n, v in top5))


if __name__ == "__main__":
    main()

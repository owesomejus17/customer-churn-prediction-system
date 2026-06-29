"""
Data cleaning + feature transformation.

Design choice: we wrap imputation, scaling and one-hot encoding in a single
scikit-learn ``ColumnTransformer``. That transformer is later embedded inside
the model ``Pipeline`` and pickled *with* the estimator, so training and
inference are guaranteed to apply identical transforms (no train/serve skew).

The user asked us to "save the scaler" — by persisting the whole pipeline we
save the scaler *and* the imputer *and* the encoder together, which is the
production-correct version of that instruction.
"""
from __future__ import annotations

import logging

import pandas as pd
from sklearn.compose import ColumnTransformer
from sklearn.impute import SimpleImputer
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import OneHotEncoder, StandardScaler

logger = logging.getLogger(__name__)

# Columns that are numeric after cleaning.
NUMERIC_FEATURES = ["tenure", "MonthlyCharges", "TotalCharges", "SeniorCitizen"]

# Everything else (object dtype) is treated as categorical.
CATEGORICAL_FEATURES = [
    "gender",
    "Partner",
    "Dependents",
    "PhoneService",
    "MultipleLines",
    "InternetService",
    "OnlineSecurity",
    "OnlineBackup",
    "DeviceProtection",
    "TechSupport",
    "StreamingTV",
    "StreamingMovies",
    "Contract",
    "PaperlessBilling",
    "PaymentMethod",
]

ALL_FEATURES = NUMERIC_FEATURES + CATEGORICAL_FEATURES


def clean_total_charges(df: pd.DataFrame) -> pd.DataFrame:
    """
    The Telco dataset encodes ~11 missing TotalCharges as a blank space " ".

    Convert those to NaN and coerce the column to float. Median imputation
    happens downstream inside the ColumnTransformer (so it's fit on train only).
    """
    if "TotalCharges" in df.columns:
        df = df.copy()
        df["TotalCharges"] = pd.to_numeric(
            df["TotalCharges"].replace(r"^\s*$", pd.NA, regex=True),
            errors="coerce",
        )
        n_missing = int(df["TotalCharges"].isna().sum())
        if n_missing:
            logger.info("Coerced %d blank TotalCharges values to NaN.", n_missing)
    return df


def prepare_features(df: pd.DataFrame) -> pd.DataFrame:
    """
    Normalize an incoming frame to exactly the columns the model expects,
    in a stable order. Used for both training rows and live inference rows.
    """
    df = clean_total_charges(df)
    missing = [c for c in ALL_FEATURES if c not in df.columns]
    if missing:
        raise ValueError(f"Input is missing required feature columns: {missing}")
    return df[ALL_FEATURES].copy()


def build_preprocessor() -> ColumnTransformer:
    """Construct the (unfitted) feature-engineering transformer."""
    numeric_pipeline = Pipeline(
        steps=[
            ("imputer", SimpleImputer(strategy="median")),
            ("scaler", StandardScaler()),
        ]
    )

    categorical_pipeline = Pipeline(
        steps=[
            ("imputer", SimpleImputer(strategy="most_frequent")),
            # handle_unknown="ignore" keeps inference robust to unseen categories.
            ("encoder", OneHotEncoder(handle_unknown="ignore", sparse_output=False)),
        ]
    )

    return ColumnTransformer(
        transformers=[
            ("num", numeric_pipeline, NUMERIC_FEATURES),
            ("cat", categorical_pipeline, CATEGORICAL_FEATURES),
        ],
        remainder="drop",
        verbose_feature_names_out=False,
    )

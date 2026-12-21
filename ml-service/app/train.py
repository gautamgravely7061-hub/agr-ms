"""Reproducible training script for the baseline Crop Recommendation ML pipeline.

Expected CSV columns (case-insensitive mapping supported):
    N, P, K, temperature, humidity, ph, rainfall, label

Example public dataset:
    Crop Recommendation Dataset (N, P, K, temperature, humidity, ph, rainfall -> label)
    Download legally from Kaggle / public academic repository and pass --csv <path>.
"""

from __future__ import annotations

import argparse
import json
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

import joblib
import pandas as pd
from sklearn.ensemble import RandomForestClassifier
from sklearn.impute import SimpleImputer
from sklearn.metrics import accuracy_score, f1_score
from sklearn.model_selection import train_test_split
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import StandardScaler

FEATURE_COLUMNS = ["N", "P", "K", "temperature", "humidity", "ph", "rainfall"]
TARGET_COLUMN = "label"


def normalize_columns(df: pd.DataFrame) -> pd.DataFrame:
    rename_map: dict[str, str] = {}
    lookup = {c.strip().lower(): c for c in df.columns}
    expected = {
        "n": "N",
        "nitrogen": "N",
        "p": "P",
        "phosphorus": "P",
        "k": "K",
        "potassium": "K",
        "temperature": "temperature",
        "humidity": "humidity",
        "ph": "ph",
        "rainfall": "rainfall",
        "label": "label",
        "crop": "label",
    }
    for key, canonical in expected.items():
        if key in lookup and canonical not in rename_map.values():
            rename_map[lookup[key]] = canonical

    normalized = df.rename(columns=rename_map)
    missing = [col for col in [*FEATURE_COLUMNS, TARGET_COLUMN] if col not in normalized.columns]
    if missing:
        raise ValueError(f"Dataset is missing required columns: {missing}")
    return normalized[[*FEATURE_COLUMNS, TARGET_COLUMN]].copy()


def train_pipeline(
    csv_path: Path,
    model_out: Path,
    metadata_out: Path,
    dataset_source: str,
    dataset_license: str,
    test_size: float = 0.2,
    random_state: int = 42,
) -> dict[str, Any]:
    raw_df = pd.read_csv(csv_path)
    df = normalize_columns(raw_df).dropna(subset=[TARGET_COLUMN])
    df[TARGET_COLUMN] = df[TARGET_COLUMN].astype(str).str.strip().str.lower()

    X = df[FEATURE_COLUMNS]
    y = df[TARGET_COLUMN]

    class_counts = y.value_counts()
    stratify_target = y if (class_counts.min() >= 2 and len(df) * test_size >= len(class_counts)) else None

    X_train, X_test, y_train, y_test = train_test_split(
        X, y, test_size=test_size, random_state=random_state, stratify=stratify_target
    )

    pipeline = Pipeline(
        steps=[
            ("imputer", SimpleImputer(strategy="median")),
            ("scaler", StandardScaler()),
            ("classifier", RandomForestClassifier(n_estimators=150, random_state=random_state)),
        ]
    )
    pipeline.fit(X_train, y_train)

    y_pred = pipeline.predict(X_test)
    accuracy = float(accuracy_score(y_test, y_pred))
    macro_f1 = float(f1_score(y_test, y_pred, average="macro", zero_division=0))

    model_out.parent.mkdir(parents=True, exist_ok=True)
    metadata_out.parent.mkdir(parents=True, exist_ok=True)
    joblib.dump(pipeline, model_out)

    metadata: dict[str, Any] = {
        "model_version": "rf-crop-baseline-v1",
        "trained_at": datetime.now(timezone.utc).isoformat(),
        "dataset_source": dataset_source,
        "dataset_license": dataset_license,
        "row_count": int(len(df)),
        "classes": sorted(y.unique().tolist()),
        "features": FEATURE_COLUMNS,
        "preprocessing": [
            "Median imputation (SimpleImputer) for missing numeric features",
            "StandardScaler normalization",
        ],
        "split": {
            "strategy": "stratified train_test_split" if stratify_target is not None else "random train_test_split",
            "test_size": test_size,
            "random_state": random_state,
            "train_rows": int(len(X_train)),
            "test_rows": int(len(X_test)),
        },
        "metrics": {
            "accuracy": round(accuracy, 4),
            "macro_f1": round(macro_f1, 4),
        },
        "limitations": [
            "Model predictions are limited to crop labels present in the training CSV.",
            "Soil moisture, soil type, and crop rotation history are not native columns in the standard 7-feature dataset and are handled as contextual warnings.",
            "Advisory decision support only; verify with local agronomic conditions.",
        ],
    }
    metadata_out.write_text(json.dumps(metadata, indent=2), encoding="utf-8")
    return metadata


def main() -> None:
    parser = argparse.ArgumentParser(description="Train baseline Crop Recommendation RandomForest pipeline.")
    parser.add_argument("--csv", required=True, type=Path, help="Path to crop recommendation CSV dataset.")
    parser.add_argument(
        "--model-out",
        type=Path,
        default=Path(__file__).resolve().parent.parent / "models" / "crop_model.joblib",
    )
    parser.add_argument(
        "--meta-out",
        type=Path,
        default=Path(__file__).resolve().parent.parent / "models" / "model_metadata.json",
    )
    parser.add_argument(
        "--source",
        default="User-supplied public crop recommendation CSV",
        help="Documented dataset source URL/name.",
    )
    parser.add_argument(
        "--license",
        default="Verify dataset license before redistribution",
        help="Documented dataset license.",
    )
    args = parser.parse_args()

    meta = train_pipeline(
        csv_path=args.csv,
        model_out=args.model_out,
        metadata_out=args.meta_out,
        dataset_source=args.source,
        dataset_license=args.license,
    )
    print(json.dumps(meta, indent=2))


if __name__ == "__main__":
    main()

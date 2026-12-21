from pathlib import Path
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    """Runtime settings loaded from environment variables or .env."""

    ml_host: str = "127.0.0.1"
    ml_port: int = 8000
    ml_environment: str = "development"
    service_name: str = "agr-ms-ml-service"
    service_version: str = "0.2.0"
    ml_model_path: str = str(Path(__file__).resolve().parent.parent / "models" / "crop_model.joblib")
    ml_metadata_path: str = str(Path(__file__).resolve().parent.parent / "models" / "model_metadata.json")

    model_config = SettingsConfigDict(env_file=".env", env_file_encoding="utf-8", extra="ignore")


settings = Settings()

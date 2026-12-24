# Python FastAPI + scikit-learn Crop Recommendation Microservice
FROM python:3.12-slim
WORKDIR /app

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1

COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY .env.example .env
COPY app ./app
COPY data ./data

# Train and embed the baseline Random Forest crop model during image build
RUN mkdir -p models && \
    python -m app.train \
      --csv data/crop_recommendation.csv \
      --model-out models/crop_model.joblib \
      --meta-out models/model_metadata.json \
      --source "Public Crop Recommendation CSV (PAIshanMadusha/crop-recommendation-model, 2200 rows)"

EXPOSE 8001
CMD ["sh", "-c", "uvicorn app.main:app --host 0.0.0.0 --port ${PORT:-8001} --workers ${WEB_CONCURRENCY:-1}"]

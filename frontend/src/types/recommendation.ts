export type RecommendationType = "CROP" | "FERTILIZER" | "IRRIGATION" | "CLIMATE";

export interface CropRecommendationPayload {
  plotId?: number | null;
  nitrogen?: number | null;
  phosphorus?: number | null;
  potassium?: number | null;
  ph?: number | null;
  moisture?: number | null;
  temperature?: number | null;
  humidity?: number | null;
  rainfall?: number | null;
  soilType?: string | null;
  season?: string | null;
  topK?: number;
}

export interface FertilizerRecommendationPayload {
  plotId?: number | null;
  cropId?: number | null;
  cropName?: string | null;
  growthStage?: string | null;
  soilType?: string | null;
  nitrogen?: number | null;
  phosphorus?: number | null;
  potassium?: number | null;
  ph?: number | null;
  soilMoisture?: number | null;
}

export interface IrrigationRecommendationPayload {
  plotId?: number | null;
  cropId?: number | null;
  cropName?: string | null;
  growthStage?: string | null;
  soilType?: string | null;
  soilMoisture?: number | null;
  temperature?: number | null;
  humidity?: number | null;
  forecastRainMm?: number | null;
  forecastMaxTempC?: number | null;
}

export interface RecommendationItem {
  id: number;
  recType: RecommendationType;
  plotId: number | null;
  plotName: string | null;
  cropId: number | null;
  cropName: string | null;
  summaryText: string | null;
  modelVersion: string;
  fallback: boolean;
  mlServiceUnavailable: boolean;
  inputSnapshotJson: string;
  outputJson: string;
  warningsText: string | null;
  createdAt: string;
}

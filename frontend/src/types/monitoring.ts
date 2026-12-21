export type HealthStatus =
  | "HEALTHY"
  | "MODERATE_STRESS"
  | "SEVERE_STRESS"
  | "DISEASED"
  | "PEST_AFFECTED";

export type DiseasePestEntryType = "DISEASE" | "PEST";

export interface CropImageItem {
  id: number;
  monitoringLogId: number;
  originalFilename: string;
  contentType: string;
  fileSizeBytes: number;
  caption: string | null;
  uploadedAt: string;
  viewUrl: string;
}

export interface MonitoringLog {
  id: number;
  cropId: number;
  cropName: string;
  growthStage: string | null;
  healthStatus: HealthStatus;
  diseaseRefId: number | null;
  diseaseRefName: string | null;
  diseaseObserved: string | null;
  pestObserved: string | null;
  soilMoisturePct: number | null;
  actionTaken: string | null;
  observedAt: string;
  notes: string | null;
  images: CropImageItem[];
  createdAt: string;
}

export interface MonitoringLogPayload {
  growthStage?: string | null;
  healthStatus: HealthStatus;
  diseaseRefId?: number | null;
  diseaseObserved?: string | null;
  pestObserved?: string | null;
  soilMoisturePct?: number | null;
  actionTaken?: string | null;
  observedAt: string;
  notes?: string | null;
}

export interface DiseasePestReference {
  id: number;
  entryType: DiseasePestEntryType;
  name: string;
  affectedCrops: string | null;
  symptoms: string | null;
  preventiveMeasures: string | null;
  correctiveMeasures: string | null;
  severityLevel: string | null;
}

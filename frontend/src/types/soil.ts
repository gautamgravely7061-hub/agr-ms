export type SoilReadingSource = "LAB" | "MANUAL" | "SENSOR";

export interface SoilBenchmark {
  id: number;
  soilType: string;
  description: string | null;
  waterRetentionClass: string | null;
  idealPhMin: number | null;
  idealPhMax: number | null;
  idealNMin: number | null;
  idealNMax: number | null;
  idealPMin: number | null;
  idealPMax: number | null;
  idealKMin: number | null;
  idealKMax: number | null;
  active: boolean;
}

export interface SoilBenchmarkPayload {
  soilType: string;
  description?: string | null;
  waterRetentionClass?: string | null;
  idealPhMin?: number | null;
  idealPhMax?: number | null;
  idealNMin?: number | null;
  idealNMax?: number | null;
  idealPMin?: number | null;
  idealPMax?: number | null;
  idealKMin?: number | null;
  idealKMax?: number | null;
  active?: boolean;
}

export interface SoilProfile {
  id: number;
  plotId: number;
  soilType: string;
  soilReferenceId: number | null;
  baselineMoisturePct: number | null;
  notes: string | null;
  referenceBenchmark: SoilBenchmark | null;
  updatedAt: string;
}

export interface SoilProfilePayload {
  soilType: string;
  soilReferenceId?: number | null;
  baselineMoisturePct?: number | null;
  notes?: string | null;
}

export interface SoilReading {
  id: number;
  soilProfileId: number;
  ph: number | null;
  nitrogenKgHa: number | null;
  phosphorusKgHa: number | null;
  potassiumKgHa: number | null;
  moisturePct: number | null;
  source: SoilReadingSource;
  labReference: string | null;
  measuredAt: string;
  notes: string | null;
}

export interface SoilReadingPayload {
  ph?: number | null;
  nitrogenKgHa?: number | null;
  phosphorusKgHa?: number | null;
  potassiumKgHa?: number | null;
  moisturePct?: number | null;
  source: SoilReadingSource;
  labReference?: string | null;
  measuredAt: string;
  notes?: string | null;
}

export interface SoilTrendSummary {
  phDelta: number | null;
  nitrogenDelta: number | null;
  phosphorusDelta: number | null;
  potassiumDelta: number | null;
  moistureDelta: number | null;
  comparedToMeasuredAt: string;
}

export interface PlotSoilOverview {
  plotId: number;
  plotName: string;
  soilProfile: SoilProfile | null;
  latestReading: SoilReading | null;
  trendSummary: SoilTrendSummary | null;
  readings: SoilReading[];
}

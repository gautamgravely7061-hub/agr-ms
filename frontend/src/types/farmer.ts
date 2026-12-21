export type AreaUnit = "ACRE" | "HECTARE" | "SQ_METER";

export interface FarmPlot {
  id: number;
  plotName: string;
  areaValue: number;
  areaUnit: AreaUnit;
  latitude: number | null;
  longitude: number | null;
  irrigationSource: string | null;
  notes: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface FarmPlotPayload {
  plotName: string;
  areaValue: number;
  areaUnit: AreaUnit;
  latitude?: number | null;
  longitude?: number | null;
  irrigationSource?: string | null;
  notes?: string | null;
}

export interface WeatherSummary {
  providerName: string;
  tempCurrentC: number | null;
  tempMinC: number | null;
  tempMaxC: number | null;
  humidityPct: number | null;
  rainfallMm: number | null;
  windSpeedKmh: number | null;
  conditionSummary: string | null;
  fetchedAt: string;
  activeAlertsCount: number;
  isDemo: boolean;
}

export interface SoilStatusSummary {
  plotName: string;
  soilType: string;
  ph: number | null;
  nitrogenKgHa: number | null;
  phosphorusKgHa: number | null;
  potassiumKgHa: number | null;
  moisturePct: number | null;
  source: string;
  measuredAt: string;
}

export interface RecommendationSummary {
  id: number;
  recType: string;
  summaryText: string | null;
  modelVersion: string;
  isFallback: boolean;
  warningsText: string | null;
  createdAt: string;
}

export interface RecentCropSummary {
  id: number;
  cropName: string;
  variety: string | null;
  plotName: string;
  status: string;
  plantingDate: string;
}

export interface FarmerDashboardResponse {
  farmerName: string;
  district: string | null;
  state: string | null;
  locationConfigured: boolean;
  totalPlots: number;
  totalCrops: number;
  activeCrops: number;
  unreadNotifications: number;
  weatherSummary: WeatherSummary | null;
  latestSoilStatus: SoilStatusSummary | null;
  recentRecommendation: RecommendationSummary | null;
  recentCrops: RecentCropSummary[];
}

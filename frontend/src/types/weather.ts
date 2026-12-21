export interface AlertThresholdConfig {
  heavyRainMmPerDay: number;
  drySpellConsecutiveDays: number;
  heatwaveTempC: number;
}

export interface CurrentWeatherDto {
  tempCurrentC: number | null;
  tempMinC: number | null;
  tempMaxC: number | null;
  humidityPct: number | null;
  rainfallMm: number | null;
  windSpeedKmh: number | null;
  conditionSummary: string | null;
  fetchedAt: string;
  expiresAt: string;
  demo: boolean;
}

export interface ForecastDayDto {
  forecastDate: string;
  tempMinC: number | null;
  tempMaxC: number | null;
  rainfallMm: number | null;
  conditionSummary: string | null;
}

export interface HistoricalSnapshotDto {
  id: number;
  providerName: string;
  tempCurrentC: number | null;
  humidityPct: number | null;
  rainfallMm: number | null;
  conditionSummary: string | null;
  fetchedAt: string;
}

export interface WeatherAlertItem {
  id: number;
  alertType: string;
  severity: "INFO" | "WARNING" | "CRITICAL";
  title: string;
  description: string;
  thresholdDetails: string | null;
  validFrom: string;
  validUntil: string | null;
  demo: boolean;
  acknowledgedAt: string | null;
}

export interface WeatherOverviewResponse {
  locationConfigured: boolean;
  locationLabel: string;
  latitude: number | null;
  longitude: number | null;
  providerName: string;
  providerStatus:
    | "LIVE"
    | "CACHED"
    | "UNAVAILABLE_USING_CACHE"
    | "UNAVAILABLE_NO_CACHE"
    | "LOCATION_REQUIRED";
  statusMessage: string;
  staleCacheFallback: boolean;
  unitsNote: string;
  thresholds: AlertThresholdConfig;
  current: CurrentWeatherDto | null;
  forecast: ForecastDayDto[];
  historicalSnapshots: HistoricalSnapshotDto[];
  alerts: WeatherAlertItem[];
  climateSuggestions: string[];
}

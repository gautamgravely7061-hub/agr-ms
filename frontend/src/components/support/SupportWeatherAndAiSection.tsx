import { useCallback, useEffect, useState, type FormEvent } from "react";
import { Link } from "react-router-dom";
import { ApiClientError } from "../../api/client";
import { recommendationApi } from "../../api/recommendationApi";
import { soilApi } from "../../api/soilApi";
import { weatherApi } from "../../api/weatherApi";
import { PUBLIC_WEATHER_HUBS } from "../../data/farmerSupportData";
import { useToast } from "../../context/ToastContext";
import type { FarmPlot } from "../../types/farmer";
import type { RecommendationItem } from "../../types/recommendation";
import type { WeatherOverviewResponse } from "../../types/weather";
import {
  Button,
  Card,
  EmptyState,
  ErrorState,
  LoadingState,
  SelectInput,
  StatusBadge,
  TextInput,
} from "../ui";

interface PublicOpenMeteoPreview {
  tempC: number | null;
  humidityPct: number | null;
  rainMm: number | null;
  windKmh: number | null;
  days: Array<{ date: string; minC: number; maxC: number; rainMm: number }>;
}

interface QuickSuitabilityResult {
  season: string;
  soilType: string;
  crops: Array<{ name: string; fit: string; note: string }>;
}

function safeParseJson(raw: string): Record<string, unknown> {
  try {
    return JSON.parse(raw) as Record<string, unknown>;
  } catch {
    return {};
  }
}

function optNum(raw: string): number | null {
  const t = raw.trim();
  return t === "" ? null : Number(t);
}

function buildQuickSuitability(
  season: string,
  soilType: string,
  phVal: number | null
): QuickSuitabilityResult {
  const bySeason: Record<string, Array<{ name: string; fit: string; note: string }>> = {
    KHARIF: [
      { name: "Rice (Paddy)", fit: "Strong Fit", note: "Requires high moisture or assured irrigation." },
      { name: "Maize", fit: "Strong Fit", note: "Performs well in well-drained loamy soils." },
      { name: "Cotton", fit: "Moderate Fit", note: "Favors black/medium soils with dry harvest window." },
    ],
    RABI: [
      { name: "Wheat", fit: "Strong Fit", note: "Ideal cool-season crop for loamy and clay-loam plots." },
      { name: "Mustard", fit: "Strong Fit", note: "Low water requirement with good winter resilience." },
      { name: "Chickpea (Gram)", fit: "Moderate Fit", note: "Benefits from neutral pH (6.0–7.5) and drainage." },
    ],
    ZAID: [
      { name: "Tomato", fit: "Strong Fit", note: "Needs consistent drip irrigation and blight monitoring." },
      { name: "Moong (Green Gram)", fit: "Strong Fit", note: "Short-duration summer pulse fixing nitrogen." },
      { name: "Watermelon / Cucumber", fit: "Moderate Fit", note: "Best on sandy-loam plots with warm sun." },
    ],
  };

  const base = bySeason[season] ?? bySeason.KHARIF;
  if (phVal != null && (phVal < 5.5 || phVal > 8.2)) {
    return {
      season,
      soilType,
      crops: base.map((item) => ({
        ...item,
        fit: "Soil Correction Advised",
        note: `pH ${phVal} is outside 5.5–8.2; apply lime/gypsum per soil lab before sowing. ${item.note}`,
      })),
    };
  }
  return { season, soilType, crops: base };
}

interface SupportWeatherAndAiSectionProps {
  isFarmer: boolean;
  plots: FarmPlot[];
  showWeather: boolean;
  showAi: boolean;
}

export function SupportWeatherAndAiSection({
  isFarmer,
  plots,
  showWeather,
  showAi,
}: SupportWeatherAndAiSectionProps) {
  const { showToast } = useToast();

  // Weather state (Farmer backend or Public Open-Meteo hub)
  const [selectedPlotId, setSelectedPlotId] = useState("");
  const [weatherOverview, setWeatherOverview] =
    useState<WeatherOverviewResponse | null>(null);
  const [weatherLoading, setWeatherLoading] = useState(false);
  const [weatherError, setWeatherError] = useState<string | null>(null);

  const [hubId, setHubId] = useState(PUBLIC_WEATHER_HUBS[0].id);
  const [publicWeather, setPublicWeather] =
    useState<PublicOpenMeteoPreview | null>(null);
  const [publicWeatherLoading, setPublicWeatherLoading] = useState(false);
  const [publicWeatherError, setPublicWeatherError] = useState<string | null>(null);

  // AI recommendation state
  const [aiPlotId, setAiPlotId] = useState("");
  const [season, setSeason] = useState("KHARIF");
  const [soilType, setSoilType] = useState("LOAMY");
  const [nitrogen, setNitrogen] = useState("");
  const [phosphorus, setPhosphorus] = useState("");
  const [potassium, setPotassium] = useState("");
  const [ph, setPh] = useState("");
  const [aiTemp, setAiTemp] = useState("");
  const [aiHumidity, setAiHumidity] = useState("");
  const [aiRainfall, setAiRainfall] = useState("");
  const [aiErrors, setAiErrors] = useState<Record<string, string>>({});
  const [submittingAi, setSubmittingAi] = useState(false);
  const [aiResult, setAiResult] = useState<RecommendationItem | null>(null);
  const [recentAi, setRecentAi] = useState<RecommendationItem[]>([]);
  const [quickPreview, setQuickPreview] = useState<QuickSuitabilityResult | null>(null);

  const loadFarmerWeather = useCallback(
    async (refresh = false) => {
      if (!isFarmer || !showWeather) return;
      setWeatherLoading(true);
      setWeatherError(null);
      try {
        const res = await weatherApi.getOverview(
          selectedPlotId ? Number(selectedPlotId) : null,
          refresh
        );
        setWeatherOverview(res);
      } catch (err) {
        setWeatherError(
          err instanceof ApiClientError
            ? err.message
            : "Unable to load backend weather overview."
        );
      } finally {
        setWeatherLoading(false);
      }
    },
    [isFarmer, showWeather, selectedPlotId]
  );

  const loadPublicHubWeather = useCallback(async () => {
    if (isFarmer || !showWeather) return;
    const hub =
      PUBLIC_WEATHER_HUBS.find((h) => h.id === hubId) ?? PUBLIC_WEATHER_HUBS[0];
    setPublicWeatherLoading(true);
    setPublicWeatherError(null);
    try {
      const url = `https://api.open-meteo.com/v1/forecast?latitude=${hub.latitude}&longitude=${hub.longitude}&current=temperature_2m,relative_humidity_2m,precipitation,wind_speed_10m&daily=temperature_2m_max,temperature_2m_min,precipitation_sum&timezone=auto&forecast_days=5`;
      const res = await fetch(url);
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const json = (await res.json()) as {
        current?: {
          temperature_2m?: number;
          relative_humidity_2m?: number;
          precipitation?: number;
          wind_speed_10m?: number;
        };
        daily?: {
          time?: string[];
          temperature_2m_max?: number[];
          temperature_2m_min?: number[];
          precipitation_sum?: number[];
        };
      };
      const dates = json.daily?.time ?? [];
      setPublicWeather({
        tempC: json.current?.temperature_2m ?? null,
        humidityPct: json.current?.relative_humidity_2m ?? null,
        rainMm: json.current?.precipitation ?? null,
        windKmh: json.current?.wind_speed_10m ?? null,
        days: dates.map((d, idx) => ({
          date: d,
          minC: json.daily?.temperature_2m_min?.[idx] ?? 0,
          maxC: json.daily?.temperature_2m_max?.[idx] ?? 0,
          rainMm: json.daily?.precipitation_sum?.[idx] ?? 0,
        })),
      });
    } catch {
      setPublicWeatherError(
        "Live Open-Meteo forecast could not be reached right now (check internet connection) or sign in to view cached farm weather."
      );
    } finally {
      setPublicWeatherLoading(false);
    }
  }, [isFarmer, showWeather, hubId]);

  useEffect(() => {
    if (isFarmer && showWeather) {
      void loadFarmerWeather(false);
    } else if (!isFarmer && showWeather) {
      void loadPublicHubWeather();
    }
  }, [isFarmer, showWeather, loadFarmerWeather, loadPublicHubWeather]);

  useEffect(() => {
    if (!isFarmer || !showAi) return;
    recommendationApi
      .listHistory("CROP", 0, 3)
      .then((res) => setRecentAi(res.items))
      .catch(() => {
        // Optional quick history
      });
  }, [isFarmer, showAi]);

  const handleAiPlotSelect = async (nextPlotId: string) => {
    setAiPlotId(nextPlotId);
    if (!nextPlotId) return;
    const id = Number(nextPlotId);
    const [soilRes, wxRes] = await Promise.allSettled([
      soilApi.getPlotSoil(id),
      weatherApi.getOverview(id, false),
    ]);
    if (soilRes.status === "fulfilled") {
      if (soilRes.value.soilProfile?.soilType) setSoilType(soilRes.value.soilProfile.soilType);
      const r = soilRes.value.latestReading;
      if (r) {
        if (r.nitrogenKgHa != null) setNitrogen(String(r.nitrogenKgHa));
        if (r.phosphorusKgHa != null) setPhosphorus(String(r.phosphorusKgHa));
        if (r.potassiumKgHa != null) setPotassium(String(r.potassiumKgHa));
        if (r.ph != null) setPh(String(r.ph));
      }
    }
    if (wxRes.status === "fulfilled" && wxRes.value.current) {
      const c = wxRes.value.current;
      if (c.tempCurrentC != null) setAiTemp(String(c.tempCurrentC));
      if (c.humidityPct != null) setAiHumidity(String(c.humidityPct));
      if (c.rainfallMm != null) setAiRainfall(String(c.rainfallMm));
    }
    setAiErrors({});
  };

  const handleAiSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!isFarmer) {
      setQuickPreview(buildQuickSuitability(season, soilType, optNum(ph)));
      showToast({
        variant: "info",
        title: "Quick Suitability Preview Ready",
        message: "Sign in as Farmer to run the FastAPI ML model and save history.",
      });
      return;
    }

    const nextErrs: Record<string, string> = {};
    const check = (key: string, raw: string, label: string, min: number, max: number) => {
      const t = raw.trim();
      if (!t) {
        nextErrs[key] = `${label} is required.`;
        return;
      }
      const val = Number(t);
      if (Number.isNaN(val) || val < min || val > max) {
        nextErrs[key] = `${label} must be between ${min} and ${max}.`;
      }
    };
    check("nitrogen", nitrogen, "Nitrogen (N)", 0, 1000);
    check("phosphorus", phosphorus, "Phosphorus (P)", 0, 1000);
    check("potassium", potassium, "Potassium (K)", 0, 1000);
    check("ph", ph, "Soil pH", 0, 14);
    check("temperature", aiTemp, "Temperature", -20, 60);
    check("humidity", aiHumidity, "Humidity", 0, 100);
    check("rainfall", aiRainfall, "Rainfall", 0, 5000);

    setAiErrors(nextErrs);
    if (Object.keys(nextErrs).length > 0) {
      showToast({
        variant: "error",
        title: "Validation required",
        message: "Complete all mandatory NPK, pH, temperature, humidity, and rainfall fields.",
      });
      return;
    }

    setSubmittingAi(true);
    try {
      const result = await recommendationApi.recommendCrop({
        plotId: aiPlotId ? Number(aiPlotId) : null,
        nitrogen: optNum(nitrogen),
        phosphorus: optNum(phosphorus),
        potassium: optNum(potassium),
        ph: optNum(ph),
        temperature: optNum(aiTemp),
        humidity: optNum(aiHumidity),
        rainfall: optNum(aiRainfall),
        soilType: soilType || null,
        season: season || null,
        topK: 3,
      });
      setAiResult(result);
      showToast({
        variant: result.mlServiceUnavailable ? "warning" : "success",
        title: result.mlServiceUnavailable
          ? "ML service unavailable"
          : "AI Crop Recommendation generated",
      });
      const updated = await recommendationApi.listHistory("CROP", 0, 3);
      setRecentAi(updated.items);
    } catch (err) {
      if (err instanceof ApiClientError && err.fieldErrors) {
        setAiErrors(err.fieldErrors);
      }
      showToast({
        variant: "error",
        title: "AI Recommendation failed",
        message:
          err instanceof ApiClientError
            ? err.message
            : "Could not reach recommendation service.",
      });
    } finally {
      setSubmittingAi(false);
    }
  };

  const parsedOutput = aiResult ? safeParseJson(aiResult.outputJson) : null;
  const rankedCrops = Array.isArray(parsedOutput?.recommendations)
    ? (parsedOutput.recommendations as Array<{
        crop: string;
        rank: number;
        score: number | null;
        reasons?: string[];
      }>)
    : [];
  const aiWarnings = Array.isArray(parsedOutput?.warnings)
    ? (parsedOutput.warnings as string[])
    : [];

  return (
    <>
      {showWeather && (
        <Card
          title="Weather Updates & Climate Alerts"
          subtitle={
            isFarmer
              ? "Live Open-Meteo weather connected to your farm coordinates, MySQL cache, and alert rules."
              : "Live regional forecast preview via Open-Meteo. Sign in as a farmer for farm-specific alerts."
          }
          action={
            <div className="row-gap">
              <StatusBadge tone={isFarmer ? "success" : "primary"}>
                {isFarmer ? "Backend Connected" : "Public Open-Meteo"}
              </StatusBadge>
              {isFarmer && (
                <Link to="/farmer/weather" className="ui-btn ui-btn-secondary">
                  Full Weather Archive
                </Link>
              )}
            </div>
          }
        >
          {isFarmer ? (
            <div className="form-stack">
              <div className="row-gap">
                <div className="support-filter-control">
                  <SelectInput
                    label="Farm Plot"
                    value={selectedPlotId}
                    onChange={(e) => setSelectedPlotId(e.target.value)}
                    options={[
                      { value: "", label: "Profile Default Location" },
                      ...plots.map((p) => ({
                        value: String(p.id),
                        label: p.plotName,
                      })),
                    ]}
                  />
                </div>
                <div style={{ alignSelf: "flex-end" }}>
                  <Button
                    variant="secondary"
                    loading={weatherLoading}
                    onClick={() => void loadFarmerWeather(true)}
                  >
                    Refresh Forecast
                  </Button>
                </div>
              </div>

              {weatherLoading && <LoadingState message="Fetching farm weather..." />}
              {weatherError && (
                <ErrorState
                  message={weatherError}
                  onRetry={() => void loadFarmerWeather(false)}
                />
              )}
              {!weatherLoading && !weatherError && weatherOverview && (
                <>
                  {!weatherOverview.locationConfigured ? (
                    <EmptyState
                      title="Coordinates Required for Farm Weather"
                      description={weatherOverview.statusMessage}
                      action={
                        <Link to="/farmer/profile" className="ui-btn ui-btn-primary">
                          Set Coordinates in Profile
                        </Link>
                      }
                    />
                  ) : (
                    <>
                      <div className="row-gap">
                        <StatusBadge tone="primary">
                          {weatherOverview.locationLabel}
                        </StatusBadge>
                        <StatusBadge
                          tone={
                            weatherOverview.providerStatus === "LIVE"
                              ? "success"
                              : "warning"
                          }
                        >
                          {weatherOverview.providerStatus}
                        </StatusBadge>
                        <span className="muted" style={{ fontSize: "0.86rem" }}>
                          {weatherOverview.statusMessage}
                        </span>
                      </div>

                      {weatherOverview.current && (
                        <div className="support-stat-grid">
                          <div className="support-stat-box">
                            <div className="support-stat-label">Temperature</div>
                            <div className="support-stat-value">
                              {weatherOverview.current.tempCurrentC ?? "—"} °C
                            </div>
                          </div>
                          <div className="support-stat-box">
                            <div className="support-stat-label">Humidity</div>
                            <div className="support-stat-value">
                              {weatherOverview.current.humidityPct ?? "—"} %
                            </div>
                          </div>
                          <div className="support-stat-box">
                            <div className="support-stat-label">Rainfall</div>
                            <div className="support-stat-value">
                              {weatherOverview.current.rainfallMm ?? "—"} mm
                            </div>
                          </div>
                          <div className="support-stat-box">
                            <div className="support-stat-label">Condition</div>
                            <div className="support-stat-value" style={{ fontSize: "0.98rem" }}>
                              {weatherOverview.current.conditionSummary ?? "Recorded"}
                            </div>
                          </div>
                        </div>
                      )}

                      {weatherOverview.alerts.length > 0 && (
                        <div className="grid-cards">
                          {weatherOverview.alerts.slice(0, 3).map((alert) => (
                            <div key={alert.id} className="support-subcard">
                              <div className="row-gap" style={{ justifyContent: "space-between" }}>
                                <strong>{alert.title}</strong>
                                <StatusBadge
                                  tone={
                                    alert.severity === "CRITICAL"
                                      ? "error"
                                      : alert.severity === "WARNING"
                                        ? "warning"
                                        : "neutral"
                                  }
                                >
                                  {alert.severity}
                                </StatusBadge>
                              </div>
                              <p className="muted" style={{ margin: "0.4rem 0 0", fontSize: "0.88rem" }}>
                                {alert.description}
                              </p>
                            </div>
                          ))}
                        </div>
                      )}

                      {weatherOverview.forecast.length > 0 && (
                        <div className="support-stat-grid">
                          {weatherOverview.forecast.slice(0, 5).map((day) => (
                            <div key={day.forecastDate} className="support-stat-box">
                              <div className="support-stat-label">{day.forecastDate}</div>
                              <div style={{ fontWeight: 700, marginTop: "0.2rem" }}>
                                {day.tempMinC ?? "—"}° / {day.tempMaxC ?? "—"}°C
                              </div>
                              <div className="muted" style={{ fontSize: "0.82rem" }}>
                                Rain: {day.rainfallMm ?? 0} mm
                              </div>
                            </div>
                          ))}
                        </div>
                      )}
                    </>
                  )}
                </>
              )}
            </div>
          ) : (
            <div className="form-stack">
              <div className="row-gap">
                <div className="support-filter-control">
                  <SelectInput
                    label="Select Agricultural Hub"
                    value={hubId}
                    onChange={(e) => setHubId(e.target.value)}
                    options={PUBLIC_WEATHER_HUBS.map((h) => ({
                      value: h.id,
                      label: h.label,
                    }))}
                  />
                </div>
                <div style={{ alignSelf: "flex-end" }}>
                  <Button
                    variant="secondary"
                    loading={publicWeatherLoading}
                    onClick={() => void loadPublicHubWeather()}
                  >
                    Refresh Regional Forecast
                  </Button>
                </div>
              </div>

              {publicWeatherLoading && <LoadingState message="Loading regional forecast..." />}
              {publicWeatherError && (
                <ErrorState
                  message={publicWeatherError}
                  onRetry={() => void loadPublicHubWeather()}
                />
              )}
              {!publicWeatherLoading && !publicWeatherError && publicWeather && (
                <>
                  <div className="support-stat-grid">
                    <div className="support-stat-box">
                      <div className="support-stat-label">Current Temp</div>
                      <div className="support-stat-value">
                        {publicWeather.tempC ?? "—"} °C
                      </div>
                    </div>
                    <div className="support-stat-box">
                      <div className="support-stat-label">Humidity</div>
                      <div className="support-stat-value">
                        {publicWeather.humidityPct ?? "—"} %
                      </div>
                    </div>
                    <div className="support-stat-box">
                      <div className="support-stat-label">Precipitation</div>
                      <div className="support-stat-value">
                        {publicWeather.rainMm ?? 0} mm
                      </div>
                    </div>
                    <div className="support-stat-box">
                      <div className="support-stat-label">Wind Speed</div>
                      <div className="support-stat-value">
                        {publicWeather.windKmh ?? "—"} km/h
                      </div>
                    </div>
                  </div>
                  <div className="support-stat-grid">
                    {publicWeather.days.map((d) => (
                      <div key={d.date} className="support-stat-box">
                        <div className="support-stat-label">{d.date}</div>
                        <div style={{ fontWeight: 700, marginTop: "0.2rem" }}>
                          {d.minC}° / {d.maxC}°C
                        </div>
                        <div className="muted" style={{ fontSize: "0.82rem" }}>
                          Rain: {d.rainMm} mm
                        </div>
                      </div>
                    ))}
                  </div>
                </>
              )}
            </div>
          )}
        </Card>
      )}

      {showAi && (
        <Card
          title="AI Crop Recommendations"
          subtitle={
            isFarmer
              ? "Runs live backend + FastAPI ML/rules prediction using your farm plot soil/weather data and saves to your audit history."
              : "Explore crop suitability by season, soil type, and pH, or sign in as a farmer to run the live FastAPI ML recommendation engine."
          }
          action={
            <div className="row-gap">
              <StatusBadge tone={isFarmer ? "success" : "neutral"}>
                {isFarmer ? "Live ML / Fallback API" : "Quick Preview"}
              </StatusBadge>
              {isFarmer ? (
                <Link to="/farmer/recommendations" className="ui-btn ui-btn-secondary">
                  Full AI Studio
                </Link>
              ) : (
                <Link to="/login" className="ui-btn ui-btn-secondary">
                  Sign In for ML Engine
                </Link>
              )}
            </div>
          }
        >
          <form onSubmit={handleAiSubmit} className="form-stack" noValidate>
            <div className="form-grid">
              {isFarmer && (
                <SelectInput
                  label="Farm Plot (Optional Auto-Fill)"
                  value={aiPlotId}
                  onChange={(e) => void handleAiPlotSelect(e.target.value)}
                  options={[
                    { value: "", label: "-- Manual Inputs --" },
                    ...plots.map((p) => ({
                      value: String(p.id),
                      label: p.plotName,
                    })),
                  ]}
                />
              )}
              <SelectInput
                label="Cropping Season"
                value={season}
                onChange={(e) => setSeason(e.target.value)}
                options={[
                  { value: "KHARIF", label: "Kharif (Monsoon)" },
                  { value: "RABI", label: "Rabi (Winter)" },
                  { value: "ZAID", label: "Zaid (Summer)" },
                ]}
              />
              <SelectInput
                label="Soil Type"
                value={soilType}
                onChange={(e) => setSoilType(e.target.value)}
                options={[
                  { value: "LOAMY", label: "Loamy" },
                  { value: "CLAY", label: "Clay" },
                  { value: "SANDY", label: "Sandy" },
                  { value: "BLACK_COTTON", label: "Black Cotton" },
                  { value: "ALLUVIAL", label: "Alluvial" },
                ]}
              />
              <TextInput
                label={isFarmer ? "Soil pH (0–14)" : "Soil pH (Optional)"}
                type="number"
                step="0.1"
                min="0"
                max="14"
                required={isFarmer}
                placeholder="e.g. 6.7"
                value={ph}
                error={aiErrors.ph}
                onChange={(e) => {
                  setPh(e.target.value);
                  setAiErrors((prev) => ({ ...prev, ph: "" }));
                }}
              />
              {isFarmer && (
                <>
                  <TextInput
                    label="Nitrogen (kg/ha)"
                    type="number"
                    min="0"
                    max="1000"
                    required
                    placeholder="e.g. 90"
                    value={nitrogen}
                    error={aiErrors.nitrogen}
                    onChange={(e) => {
                      setNitrogen(e.target.value);
                      setAiErrors((prev) => ({ ...prev, nitrogen: "" }));
                    }}
                  />
                  <TextInput
                    label="Phosphorus (kg/ha)"
                    type="number"
                    min="0"
                    max="1000"
                    required
                    placeholder="e.g. 42"
                    value={phosphorus}
                    error={aiErrors.phosphorus}
                    onChange={(e) => {
                      setPhosphorus(e.target.value);
                      setAiErrors((prev) => ({ ...prev, phosphorus: "" }));
                    }}
                  />
                  <TextInput
                    label="Potassium (kg/ha)"
                    type="number"
                    min="0"
                    max="1000"
                    required
                    placeholder="e.g. 43"
                    value={potassium}
                    error={aiErrors.potassium}
                    onChange={(e) => {
                      setPotassium(e.target.value);
                      setAiErrors((prev) => ({ ...prev, potassium: "" }));
                    }}
                  />
                  <TextInput
                    label="Temperature (°C)"
                    type="number"
                    step="0.1"
                    min="-20"
                    max="60"
                    required
                    placeholder="e.g. 23.5"
                    value={aiTemp}
                    error={aiErrors.temperature}
                    onChange={(e) => {
                      setAiTemp(e.target.value);
                      setAiErrors((prev) => ({ ...prev, temperature: "" }));
                    }}
                  />
                  <TextInput
                    label="Humidity (%)"
                    type="number"
                    step="0.1"
                    min="0"
                    max="100"
                    required
                    placeholder="e.g. 80"
                    value={aiHumidity}
                    error={aiErrors.humidity}
                    onChange={(e) => {
                      setAiHumidity(e.target.value);
                      setAiErrors((prev) => ({ ...prev, humidity: "" }));
                    }}
                  />
                  <TextInput
                    label="Rainfall (mm)"
                    type="number"
                    step="0.1"
                    min="0"
                    max="5000"
                    required
                    placeholder="e.g. 205"
                    value={aiRainfall}
                    error={aiErrors.rainfall}
                    onChange={(e) => {
                      setAiRainfall(e.target.value);
                      setAiErrors((prev) => ({ ...prev, rainfall: "" }));
                    }}
                  />
                </>
              )}
            </div>

            <div className="row-gap">
              <Button type="submit" loading={submittingAi}>
                {isFarmer ? "Generate AI Crop Recommendation" : "Preview Crop Suitability"}
              </Button>
            </div>
          </form>

          {aiResult && (
            <div className="support-subcard" style={{ marginTop: "1rem" }}>
              <div className="row-gap" style={{ justifyContent: "space-between" }}>
                <strong>Latest Recommendation Result</strong>
                <div className="row-gap">
                  <StatusBadge tone="primary">{aiResult.modelVersion}</StatusBadge>
                  {aiResult.fallback && (
                    <StatusBadge tone="warning">FALLBACK / RULES</StatusBadge>
                  )}
                </div>
              </div>
              <p style={{ margin: "0.5rem 0" }}>{aiResult.summaryText}</p>
              {rankedCrops.length > 0 && (
                <div className="grid-cards" style={{ marginTop: "0.6rem" }}>
                  {rankedCrops.map((rc) => (
                    <div key={`${rc.rank}-${rc.crop}`} className="ui-card" style={{ padding: "0.9rem" }}>
                      <div className="row-gap" style={{ justifyContent: "space-between" }}>
                        <strong>
                          #{rc.rank} {rc.crop}
                        </strong>
                        <StatusBadge tone="neutral">
                          {rc.score != null ? `Score ${rc.score.toFixed(2)}` : "Rules Rank"}
                        </StatusBadge>
                      </div>
                      {rc.reasons && rc.reasons.length > 0 && (
                        <ul className="support-meta-list">
                          {rc.reasons.map((reason, idx) => (
                            <li key={idx}>{reason}</li>
                          ))}
                        </ul>
                      )}
                    </div>
                  ))}
                </div>
              )}
              {aiWarnings.length > 0 && (
                <div className="ui-alert ui-alert-info" style={{ marginTop: "0.75rem" }}>
                  {aiWarnings.join(" • ")}
                </div>
              )}
            </div>
          )}

          {!isFarmer && quickPreview && (
            <div className="support-subcard" style={{ marginTop: "1rem" }}>
              <div className="row-gap" style={{ justifyContent: "space-between" }}>
                <strong>
                  Seasonal Suitability ({quickPreview.season} • {quickPreview.soilType})
                </strong>
                <StatusBadge tone="neutral">Agronomic Preview</StatusBadge>
              </div>
              <div className="grid-cards" style={{ marginTop: "0.65rem" }}>
                {quickPreview.crops.map((c) => (
                  <div key={c.name} className="ui-card" style={{ padding: "0.9rem" }}>
                    <div className="row-gap" style={{ justifyContent: "space-between" }}>
                      <strong>{c.name}</strong>
                      <StatusBadge tone="primary">{c.fit}</StatusBadge>
                    </div>
                    <p className="muted" style={{ margin: "0.4rem 0 0", fontSize: "0.86rem" }}>
                      {c.note}
                    </p>
                  </div>
                ))}
              </div>
            </div>
          )}

          {isFarmer && recentAi.length > 0 && !aiResult && (
            <div style={{ marginTop: "1rem" }}>
              <div className="ui-field-label" style={{ marginBottom: "0.4rem" }}>
                Recent Saved Crop Recommendations
              </div>
              <div className="grid-cards">
                {recentAi.map((item) => (
                  <div key={item.id} className="support-subcard">
                    <div className="row-gap" style={{ justifyContent: "space-between" }}>
                      <StatusBadge tone="primary">{item.modelVersion}</StatusBadge>
                      <span className="muted" style={{ fontSize: "0.78rem" }}>
                        {new Date(item.createdAt).toLocaleDateString()}
                      </span>
                    </div>
                    <p style={{ margin: "0.45rem 0 0", fontSize: "0.9rem" }}>
                      {item.summaryText ?? "Saved crop recommendation."}
                    </p>
                  </div>
                ))}
              </div>
            </div>
          )}
        </Card>
      )}
    </>
  );
}

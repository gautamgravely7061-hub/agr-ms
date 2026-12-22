import { useCallback, useEffect, useState, type FormEvent } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { ApiClientError } from "../api/client";
import { cropApi } from "../api/cropApi";
import { farmerApi } from "../api/farmerApi";
import { recommendationApi } from "../api/recommendationApi";
import { soilApi } from "../api/soilApi";
import { weatherApi } from "../api/weatherApi";
import {
  Button,
  Card,
  DataTable,
  ErrorState,
  LoadingState,
  SelectInput,
  StatusBadge,
  TextInput,
  type DataColumn,
} from "../components/ui";
import { useToast } from "../context/ToastContext";
import { WorkspaceLayout } from "../layouts/WorkspaceLayout";
import type { CropSummary, PagedResponse } from "../types/crop";
import type { FarmPlot } from "../types/farmer";
import type {
  RecommendationItem,
  RecommendationType,
} from "../types/recommendation";

type AdvisorMode = "CROP" | "FERTILIZER" | "IRRIGATION";

type RecField =
  | "cropName"
  | "nitrogen"
  | "phosphorus"
  | "potassium"
  | "ph"
  | "moisture"
  | "temperature"
  | "humidity"
  | "rainfall";

function optNum(raw: string): number | null {
  const trimmed = raw.trim();
  return trimmed === "" ? null : Number(trimmed);
}

function safeParseJson(raw: string): Record<string, unknown> {
  try {
    return JSON.parse(raw) as Record<string, unknown>;
  } catch {
    return {};
  }
}

function formatCropName(name: string): string {
  const cleaned = name.trim();
  if (!cleaned) return "Unknown Crop";
  return cleaned.charAt(0).toUpperCase() + cleaned.slice(1);
}

function validateNumericRange(
  raw: string,
  label: string,
  required: boolean,
  min: number,
  max: number,
  unit = ""
): string | undefined {
  const trimmed = raw.trim();
  if (!trimmed) {
    return required ? `${label} is required.` : undefined;
  }
  const num = Number(trimmed);
  if (Number.isNaN(num) || !Number.isFinite(num)) {
    return `${label} must be a valid number.`;
  }
  if (num < min || num > max) {
    return `${label} must be between ${min} and ${max}${unit ? ` ${unit}` : ""}.`;
  }
  return undefined;
}

export function FarmerRecommendationsPage() {
  const { showToast } = useToast();
  const [searchParams] = useSearchParams();
  const initialModeParam = searchParams.get("mode")?.toUpperCase();
  const initialMode: AdvisorMode =
    initialModeParam === "FERTILIZER" || initialModeParam === "IRRIGATION"
      ? initialModeParam
      : "CROP";

  const [mode, setMode] = useState<AdvisorMode>(initialMode);
  const [plots, setPlots] = useState<FarmPlot[]>([]);
  const [crops, setCrops] = useState<CropSummary[]>([]);
  const [selectedRec, setSelectedRec] = useState<RecommendationItem | null>(
    null
  );

  // History
  const [historyFilter, setHistoryFilter] = useState<RecommendationType | "">(
    ""
  );
  const [historyPage, setHistoryPage] =
    useState<PagedResponse<RecommendationItem> | null>(null);
  const [historyLoading, setHistoryLoading] = useState(true);
  const [historyError, setHistoryError] = useState<string | null>(null);
  const [page, setPage] = useState(0);

  // Shared inputs
  const [plotId, setPlotId] = useState("");
  const [cropId, setCropId] = useState("");
  const [cropName, setCropName] = useState("");
  const [growthStage, setGrowthStage] = useState("");
  const [soilType, setSoilType] = useState("");
  const [season, setSeason] = useState("KHARIF");
  const [nitrogen, setNitrogen] = useState("");
  const [phosphorus, setPhosphorus] = useState("");
  const [potassium, setPotassium] = useState("");
  const [ph, setPh] = useState("");
  const [moisture, setMoisture] = useState("");
  const [temperature, setTemperature] = useState("");
  const [humidity, setHumidity] = useState("");
  const [rainfall, setRainfall] = useState("");
  const [autoFillingPlot, setAutoFillingPlot] = useState(false);
  const [autoFillNotice, setAutoFillNotice] = useState<string | null>(null);

  const [formError, setFormError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<
    Partial<Record<RecField, string>>
  >({});
  const [submitting, setSubmitting] = useState(false);

  const loadHistory = useCallback(async () => {
    setHistoryLoading(true);
    setHistoryError(null);
    try {
      setHistoryPage(
        await recommendationApi.listHistory(historyFilter, page, 8)
      );
    } catch (err) {
      setHistoryError(
        err instanceof ApiClientError
          ? err.message
          : "Unable to load recommendation history."
      );
    } finally {
      setHistoryLoading(false);
    }
  }, [historyFilter, page]);

  useEffect(() => {
    Promise.all([
      farmerApi.listPlots(),
      cropApi.listCrops({ page: 0, size: 50 }),
    ])
      .then(([p, c]) => {
        setPlots(p);
        setCrops(c.items);
        const queryPlotId = searchParams.get("plotId");
        if (queryPlotId && p.some((item) => String(item.id) === queryPlotId)) {
          void handlePlotChange(queryPlotId);
        }
      })
      .catch(() => {
        // Optional selectors
      });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    const modeParam = searchParams.get("mode")?.toUpperCase();
    if (
      modeParam === "CROP" ||
      modeParam === "FERTILIZER" ||
      modeParam === "IRRIGATION"
    ) {
      setMode(modeParam);
      setFormError(null);
      setFieldErrors({});
    }
  }, [searchParams]);

  useEffect(() => {
    void loadHistory();
  }, [loadHistory]);

  const clearFieldError = (field: RecField) => {
    setFieldErrors((prev) => {
      if (!(field in prev)) return prev;
      const next = { ...prev };
      delete next[field];
      return next;
    });
    setFormError(null);
  };

  const handlePlotChange = async (nextPlotId: string) => {
    setPlotId(nextPlotId);
    setFormError(null);
    setAutoFillNotice(null);
    if (!nextPlotId) return;

    setAutoFillingPlot(true);
    try {
      const id = Number(nextPlotId);
      const [soilOverview, weatherOverview] = await Promise.allSettled([
        soilApi.getPlotSoil(id),
        weatherApi.getOverview(id, false),
      ]);

      let filledSoil = false;
      let filledWeather = false;

      if (soilOverview.status === "fulfilled") {
        const s = soilOverview.value;
        if (s.soilProfile?.soilType) {
          setSoilType(s.soilProfile.soilType);
        }
        const latest = s.latestReading;
        if (latest) {
          if (latest.nitrogenKgHa != null) {
            setNitrogen(String(latest.nitrogenKgHa));
            clearFieldError("nitrogen");
            filledSoil = true;
          }
          if (latest.phosphorusKgHa != null) {
            setPhosphorus(String(latest.phosphorusKgHa));
            clearFieldError("phosphorus");
            filledSoil = true;
          }
          if (latest.potassiumKgHa != null) {
            setPotassium(String(latest.potassiumKgHa));
            clearFieldError("potassium");
            filledSoil = true;
          }
          if (latest.ph != null) {
            setPh(String(latest.ph));
            clearFieldError("ph");
            filledSoil = true;
          }
          if (latest.moisturePct != null) {
            setMoisture(String(latest.moisturePct));
            clearFieldError("moisture");
          }
        } else if (s.soilProfile?.baselineMoisturePct != null) {
          setMoisture(String(s.soilProfile.baselineMoisturePct));
        }
      }

      if (weatherOverview.status === "fulfilled" && weatherOverview.value.current) {
        const cur = weatherOverview.value.current;
        if (cur.tempCurrentC != null) {
          setTemperature(String(cur.tempCurrentC));
          clearFieldError("temperature");
          filledWeather = true;
        }
        if (cur.humidityPct != null) {
          setHumidity(String(cur.humidityPct));
          clearFieldError("humidity");
          filledWeather = true;
        }
        if (cur.rainfallMm != null) {
          setRainfall(String(cur.rainfallMm));
          clearFieldError("rainfall");
          filledWeather = true;
        }
      }

      if (!filledSoil || !filledWeather) {
        const missingParts = [
          !filledSoil ? "soil readings" : null,
          !filledWeather ? "live weather" : null,
        ].filter(Boolean);
        setAutoFillNotice(
          `Plot selected, but no saved ${missingParts.join(" or ")} found in DB yet. Enter the remaining values below or click "Load Seasonal Sample".`
        );
      } else {
        setAutoFillNotice(
          "Plot soil readings and latest weather telemetry loaded automatically."
        );
      }
    } finally {
      setAutoFillingPlot(false);
    }
  };

  const validateFormInputs = (): boolean => {
    const nextErrors: Partial<Record<RecField, string>> = {};

    const moistureErr = validateNumericRange(
      moisture,
      "Soil Moisture",
      false,
      0,
      100,
      "%"
    );
    if (moistureErr) nextErrors.moisture = moistureErr;

    if (mode === "CROP") {
      const nErr = validateNumericRange(nitrogen, "Nitrogen (N)", true, 0, 1000, "kg/ha");
      if (nErr) nextErrors.nitrogen = nErr;
      const pErr = validateNumericRange(phosphorus, "Phosphorus (P)", true, 0, 1000, "kg/ha");
      if (pErr) nextErrors.phosphorus = pErr;
      const kErr = validateNumericRange(potassium, "Potassium (K)", true, 0, 1000, "kg/ha");
      if (kErr) nextErrors.potassium = kErr;
      const phErr = validateNumericRange(ph, "Soil pH", true, 0, 14);
      if (phErr) nextErrors.ph = phErr;
      const tempErr = validateNumericRange(temperature, "Temperature", true, -20, 60, "°C");
      if (tempErr) nextErrors.temperature = tempErr;
      const humErr = validateNumericRange(humidity, "Humidity", true, 0, 100, "%");
      if (humErr) nextErrors.humidity = humErr;
      const rainErr = validateNumericRange(rainfall, "Rainfall", true, 0, 5000, "mm");
      if (rainErr) nextErrors.rainfall = rainErr;
    } else if (mode === "FERTILIZER") {
      if (!cropId && !cropName.trim()) {
        nextErrors.cropName = "Select an existing crop or enter a crop name.";
      }
      const nErr = validateNumericRange(nitrogen, "Nitrogen (N)", false, 0, 1000, "kg/ha");
      if (nErr) nextErrors.nitrogen = nErr;
      const pErr = validateNumericRange(phosphorus, "Phosphorus (P)", false, 0, 1000, "kg/ha");
      if (pErr) nextErrors.phosphorus = pErr;
      const kErr = validateNumericRange(potassium, "Potassium (K)", false, 0, 1000, "kg/ha");
      if (kErr) nextErrors.potassium = kErr;
      const phErr = validateNumericRange(ph, "Soil pH", false, 0, 14);
      if (phErr) nextErrors.ph = phErr;
    } else {
      if (!cropId && !cropName.trim()) {
        nextErrors.cropName = "Select an existing crop or enter a crop name.";
      }
      const tempErr = validateNumericRange(temperature, "Temperature", false, -20, 60, "°C");
      if (tempErr) nextErrors.temperature = tempErr;
      const humErr = validateNumericRange(humidity, "Humidity", false, 0, 100, "%");
      if (humErr) nextErrors.humidity = humErr;
      const rainErr = validateNumericRange(rainfall, "Forecast Rain", false, 0, 5000, "mm");
      if (rainErr) nextErrors.rainfall = rainErr;
    }

    setFieldErrors(nextErrors);
    return Object.keys(nextErrors).length === 0;
  };

  const handleModeSwitch = (nextMode: AdvisorMode) => {
    setMode(nextMode);
    setFormError(null);
    setFieldErrors({});
  };

  const handleClearManualInputs = () => {
    setPlotId("");
    setNitrogen("");
    setPhosphorus("");
    setPotassium("");
    setPh("");
    setMoisture("");
    setTemperature("");
    setHumidity("");
    setRainfall("");
    setSoilType("");
    setFormError(null);
    setAutoFillNotice(null);
    setFieldErrors({});
  };

  const handleFillSampleProfile = () => {
    if (season === "RABI") {
      setNitrogen("35");
      setPhosphorus("62");
      setPotassium("78");
      setPh("6.7");
      setMoisture("42");
      setTemperature("18.5");
      setHumidity("48");
      setRainfall("65");
      setSoilType("LOAMY");
    } else if (season === "ZAID") {
      setNitrogen("88");
      setPhosphorus("22");
      setPotassium("50");
      setPh("6.5");
      setMoisture("55");
      setTemperature("29.0");
      setHumidity("84");
      setRainfall("52");
      setSoilType("SANDY");
    } else {
      setNitrogen("90");
      setPhosphorus("45");
      setPotassium("42");
      setPh("6.4");
      setMoisture("68");
      setTemperature("24.5");
      setHumidity("81");
      setRainfall("210");
      setSoilType("ALLUVIAL");
    }
    setFormError(null);
    setFieldErrors({});
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (submitting) return;
    setFormError(null);

    if (!validateFormInputs()) {
      const msg =
        "Please complete all mandatory soil and weather inputs with valid ranges.";
      setFormError(msg);
      showToast({
        variant: "error",
        title: "Validation required",
        message: msg,
      });
      return;
    }

    setSubmitting(true);
    try {
      let result: RecommendationItem;
      if (mode === "CROP") {
        result = await recommendationApi.recommendCrop({
          plotId: plotId ? Number(plotId) : null,
          nitrogen: optNum(nitrogen),
          phosphorus: optNum(phosphorus),
          potassium: optNum(potassium),
          ph: optNum(ph),
          moisture: optNum(moisture),
          temperature: optNum(temperature),
          humidity: optNum(humidity),
          rainfall: optNum(rainfall),
          soilType: soilType.trim() || null,
          season: season.trim() || null,
          topK: 3,
        });
      } else if (mode === "FERTILIZER") {
        result = await recommendationApi.recommendFertilizer({
          plotId: plotId ? Number(plotId) : null,
          cropId: cropId ? Number(cropId) : null,
          cropName: cropName.trim() || null,
          growthStage: growthStage.trim() || null,
          soilType: soilType.trim() || null,
          nitrogen: optNum(nitrogen),
          phosphorus: optNum(phosphorus),
          potassium: optNum(potassium),
          ph: optNum(ph),
          soilMoisture: optNum(moisture),
        });
      } else {
        result = await recommendationApi.recommendIrrigation({
          plotId: plotId ? Number(plotId) : null,
          cropId: cropId ? Number(cropId) : null,
          cropName: cropName.trim() || null,
          growthStage: growthStage.trim() || null,
          soilType: soilType.trim() || null,
          soilMoisture: optNum(moisture),
          temperature: optNum(temperature),
          humidity: optNum(humidity),
          forecastRainMm: optNum(rainfall),
        });
      }
      setSelectedRec(result);
      showToast({
        variant: result.mlServiceUnavailable ? "warning" : "success",
        title: result.mlServiceUnavailable
          ? "ML service unavailable"
          : "Recommendation generated & saved",
      });
      setPage(0);
      await loadHistory();
    } catch (err) {
      if (err instanceof ApiClientError) {
        setFormError(err.message);
        if (err.fieldErrors) {
          setFieldErrors(err.fieldErrors as Partial<Record<RecField, string>>);
        }
        showToast({
          variant: "error",
          title: "Advisory failed",
          message: err.message,
        });
      } else {
        const msg = "Could not generate recommendation.";
        setFormError(msg);
        showToast({
          variant: "error",
          title: "Advisory failed",
          message: msg,
        });
      }
    } finally {
      setSubmitting(false);
    }
  };

  const parsedOutput = selectedRec ? safeParseJson(selectedRec.outputJson) : null;
  const assumptions = Array.isArray(parsedOutput?.assumptions)
    ? (parsedOutput.assumptions as string[])
    : [];
  const warnings = Array.isArray(parsedOutput?.warnings)
    ? (parsedOutput.warnings as string[])
    : [];
  const rationale = Array.isArray(parsedOutput?.rationale)
    ? (parsedOutput.rationale as string[])
    : [];
  const suggestedActions = Array.isArray(parsedOutput?.suggested_actions)
    ? (parsedOutput.suggested_actions as string[])
    : [];
  const cropRanked = Array.isArray(parsedOutput?.recommendations)
    ? (parsedOutput.recommendations as Array<{
        crop: string;
        rank: number;
        score: number | null;
        score_type?: string;
        reasons?: string[];
      }>)
    : [];

  const historyCols: DataColumn<RecommendationItem>[] = [
    {
      key: "createdAt",
      header: "Timestamp",
      render: (r) => new Date(r.createdAt).toLocaleString(),
    },
    {
      key: "type",
      header: "Type",
      render: (r) => <StatusBadge tone="primary">{r.recType}</StatusBadge>,
    },
    {
      key: "summary",
      header: "Summary",
      render: (r) => r.summaryText ?? "—",
    },
    {
      key: "model",
      header: "Engine",
      render: (r) => (
        <div className="row-gap">
          <span>{r.modelVersion}</span>
          {r.mlServiceUnavailable ? (
            <StatusBadge tone="error">ML OFFLINE</StatusBadge>
          ) : (
            r.fallback && <StatusBadge tone="warning">FALLBACK / RULES</StatusBadge>
          )}
        </div>
      ),
    },
    {
      key: "actions",
      header: "Inspect",
      render: (r) => (
        <Button variant="secondary" onClick={() => setSelectedRec(r)}>
          View Rationale
        </Button>
      ),
    },
  ];

  return (
    <WorkspaceLayout title="AI-Based Recommendations">
      <div className="form-stack">
        <Card
          title="Select Advisory Type"
          subtitle="Crop prediction requires complete N, P, K, Soil pH, Temperature, Humidity, and Rainfall values (no silent dataset median substitution)."
        >
          <div className="row-gap" style={{ justifyContent: "space-between" }}>
            <div className="row-gap">
              <Button
                variant={mode === "CROP" ? "primary" : "secondary"}
                onClick={() => handleModeSwitch("CROP")}
              >
                Smart Crop Recommendation
              </Button>
              <Button
                variant={mode === "FERTILIZER" ? "primary" : "secondary"}
                onClick={() => handleModeSwitch("FERTILIZER")}
              >
                Fertilizer Recommendation
              </Button>
              <Button
                variant={mode === "IRRIGATION" ? "primary" : "secondary"}
                onClick={() => handleModeSwitch("IRRIGATION")}
              >
                Irrigation Advisory
              </Button>
            </div>
            {mode === "CROP" && (
              <Button
                type="button"
                variant="secondary"
                onClick={handleFillSampleProfile}
              >
                Load Seasonal Sample ({season || "KHARIF"})
              </Button>
            )}
          </div>
        </Card>

        <Card
          title={`Request ${mode} Recommendation`}
          subtitle={
            mode === "CROP"
              ? "Selecting a plot pre-fills stored soil & weather readings; please fill any remaining mandatory (*) values."
              : "Specify crop context and available field measurements."
          }
        >
          <form onSubmit={handleSubmit} className="form-stack" noValidate>
            {formError && <ErrorState message={formError} />}
            {autoFillNotice && (
              <div className="ui-alert ui-alert-info">{autoFillNotice}</div>
            )}

            <div className="form-grid">
              <SelectInput
                label="Farm Plot (Optional Auto-Fill)"
                value={plotId}
                hint={
                  autoFillingPlot
                    ? "Loading plot soil & weather readings..."
                    : undefined
                }
                options={[
                  { value: "", label: "-- Manual Inputs --" },
                  ...plots.map((p) => ({
                    value: String(p.id),
                    label: p.plotName,
                  })),
                ]}
                onChange={(e) => void handlePlotChange(e.target.value)}
              />

              {mode !== "CROP" && (
                <SelectInput
                  label="Existing Crop (Optional)"
                  value={cropId}
                  options={[
                    { value: "", label: "-- Specify Crop Name Below --" },
                    ...crops.map((c) => ({
                      value: String(c.id),
                      label: `${c.cropName} (${c.plotName})`,
                    })),
                  ]}
                  onChange={(e) => {
                    setCropId(e.target.value);
                    clearFieldError("cropName");
                    const found = crops.find(
                      (c) => String(c.id) === e.target.value
                    );
                    if (found) {
                      setCropName(found.cropName);
                      setGrowthStage(found.growthStage ?? "");
                    }
                  }}
                />
              )}

              {mode !== "CROP" && (
                <TextInput
                  label="Crop Name"
                  required={!cropId}
                  value={cropName}
                  error={fieldErrors.cropName}
                  onChange={(e) => {
                    setCropName(e.target.value);
                    clearFieldError("cropName");
                  }}
                  placeholder="e.g., Wheat, Tomato, Rice"
                />
              )}
            </div>

            <div className="form-grid">
              {mode === "CROP" ? (
                <SelectInput
                  label="Cropping Season"
                  value={season}
                  options={[
                    { value: "KHARIF", label: "Kharif (Monsoon: Jun – Oct)" },
                    { value: "RABI", label: "Rabi (Winter: Nov – Mar)" },
                    { value: "ZAID", label: "Zaid (Summer: Mar – Jun)" },
                    { value: "PERENNIAL", label: "Perennial / Year-Round" },
                  ]}
                  onChange={(e) => setSeason(e.target.value)}
                />
              ) : (
                <TextInput
                  label="Growth Stage"
                  value={growthStage}
                  onChange={(e) => setGrowthStage(e.target.value)}
                  placeholder="e.g., VEGETATIVE, FLOWERING"
                />
              )}
              <SelectInput
                label="Soil Type"
                value={soilType}
                options={[
                  { value: "", label: "-- Select Soil Type (Optional) --" },
                  { value: "LOAMY", label: "Loamy Soil" },
                  { value: "ALLUVIAL", label: "Alluvial Soil" },
                  { value: "BLACK", label: "Black (Regur) Soil" },
                  { value: "RED", label: "Red Soil" },
                  { value: "SANDY", label: "Sandy Soil" },
                  { value: "CLAYEY", label: "Clayey Soil" },
                ]}
                onChange={(e) => setSoilType(e.target.value)}
              />
              <TextInput
                label="Soil Moisture (%)"
                type="number"
                step="0.01"
                min="0"
                max="100"
                value={moisture}
                error={fieldErrors.moisture}
                onChange={(e) => {
                  setMoisture(e.target.value);
                  clearFieldError("moisture");
                }}
              />
            </div>

            {mode !== "IRRIGATION" && (
              <div className="form-grid">
                <TextInput
                  label="Nitrogen (N, kg/ha)"
                  type="number"
                  step="0.01"
                  min="0"
                  max="1000"
                  required={mode === "CROP"}
                  value={nitrogen}
                  error={fieldErrors.nitrogen}
                  placeholder="e.g., 90"
                  onChange={(e) => {
                    setNitrogen(e.target.value);
                    clearFieldError("nitrogen");
                  }}
                />
                <TextInput
                  label="Phosphorus (P, kg/ha)"
                  type="number"
                  step="0.01"
                  min="0"
                  max="1000"
                  required={mode === "CROP"}
                  value={phosphorus}
                  error={fieldErrors.phosphorus}
                  placeholder="e.g., 42"
                  onChange={(e) => {
                    setPhosphorus(e.target.value);
                    clearFieldError("phosphorus");
                  }}
                />
                <TextInput
                  label="Potassium (K, kg/ha)"
                  type="number"
                  step="0.01"
                  min="0"
                  max="1000"
                  required={mode === "CROP"}
                  value={potassium}
                  error={fieldErrors.potassium}
                  placeholder="e.g., 43"
                  onChange={(e) => {
                    setPotassium(e.target.value);
                    clearFieldError("potassium");
                  }}
                />
                <TextInput
                  label="Soil pH (0–14)"
                  type="number"
                  step="0.01"
                  min="0"
                  max="14"
                  required={mode === "CROP"}
                  value={ph}
                  error={fieldErrors.ph}
                  placeholder="e.g., 6.5"
                  onChange={(e) => {
                    setPh(e.target.value);
                    clearFieldError("ph");
                  }}
                />
              </div>
            )}

            {mode !== "FERTILIZER" && (
              <div className="form-grid">
                <TextInput
                  label="Temperature (°C)"
                  type="number"
                  step="0.1"
                  min="-20"
                  max="60"
                  required={mode === "CROP"}
                  value={temperature}
                  error={fieldErrors.temperature}
                  placeholder="e.g., 24.5"
                  onChange={(e) => {
                    setTemperature(e.target.value);
                    clearFieldError("temperature");
                  }}
                />
                <TextInput
                  label="Humidity (%)"
                  type="number"
                  step="0.1"
                  min="0"
                  max="100"
                  required={mode === "CROP"}
                  value={humidity}
                  error={fieldErrors.humidity}
                  placeholder="e.g., 80"
                  onChange={(e) => {
                    setHumidity(e.target.value);
                    clearFieldError("humidity");
                  }}
                />
                <TextInput
                  label={
                    mode === "IRRIGATION"
                      ? "Forecast Rain (mm)"
                      : "Rainfall (mm)"
                  }
                  type="number"
                  step="0.1"
                  min="0"
                  max="5000"
                  required={mode === "CROP"}
                  value={rainfall}
                  error={fieldErrors.rainfall}
                  placeholder="e.g., 205"
                  onChange={(e) => {
                    setRainfall(e.target.value);
                    clearFieldError("rainfall");
                  }}
                />
              </div>
            )}

            <div className="row-gap">
              <Button type="submit" loading={submitting} disabled={submitting}>
                Generate Recommendation
              </Button>
              <Button
                type="button"
                variant="ghost"
                onClick={handleClearManualInputs}
                disabled={submitting}
              >
                Clear Fields
              </Button>
            </div>
          </form>
        </Card>

        {selectedRec && (
          <Card
            title={`Advisory Result (${selectedRec.recType})`}
            subtitle={`Generated at ${new Date(selectedRec.createdAt).toLocaleString()} • Model/Rule: ${selectedRec.modelVersion}`}
            action={
              <StatusBadge
                tone={
                  selectedRec.mlServiceUnavailable
                    ? "error"
                    : selectedRec.fallback
                      ? "warning"
                      : "success"
                }
              >
                {selectedRec.mlServiceUnavailable
                  ? "ML OFFLINE FALLBACK"
                  : selectedRec.fallback
                    ? "RULES / FALLBACK"
                    : "ML MODEL"}
              </StatusBadge>
            }
          >
            <div className="form-stack">
              <p style={{ margin: 0 }}>
                <strong>Summary:</strong> {selectedRec.summaryText}
              </p>

              {cropRanked.length > 0 && (
                <div className="form-stack">
                  <div className="ui-alert ui-alert-success">
                    <div
                      className="row-gap"
                      style={{ justifyContent: "space-between" }}
                    >
                      <div>
                        <strong>
                          Best Match: {formatCropName(cropRanked[0].crop)}
                        </strong>{" "}
                        {cropRanked[0].score !== null &&
                          `(${(cropRanked[0].score * 100).toFixed(1)}% ML confidence)`}
                        {season ? ` • Context Season: ${season}` : ""}
                        {soilType ? ` • Soil: ${soilType}` : ""}
                      </div>
                      <Link
                        to={`/farmer/crops?crop=${encodeURIComponent(
                          formatCropName(cropRanked[0].crop)
                        )}${plotId ? `&plotId=${plotId}` : ""}`}
                        className="ui-btn ui-btn-primary"
                      >
                        Plan {formatCropName(cropRanked[0].crop)} on Plot
                      </Link>
                    </div>
                  </div>
                  <strong>Ranked Crop Predictions &amp; Confidence Scores:</strong>
                  <div className="grid-cards" style={{ marginTop: "0.7rem" }}>
                    {cropRanked.map((item) => {
                      const pct =
                        item.score !== null
                          ? Math.round(item.score * 1000) / 10
                          : null;
                      return (
                        <div key={item.rank} className="support-subcard">
                          <div
                            className="row-gap"
                            style={{ justifyContent: "space-between" }}
                          >
                            <strong>
                              #{item.rank} {formatCropName(item.crop)}
                            </strong>
                            <StatusBadge
                              tone={item.rank === 1 ? "success" : "primary"}
                            >
                              {pct !== null
                                ? `${pct.toFixed(1)}% (${item.score?.toFixed(2)})`
                                : "Rules Rank"}
                            </StatusBadge>
                          </div>

                          {pct !== null && (
                            <div
                              className="confidence-track"
                              aria-label={`Confidence ${pct.toFixed(1)}%`}
                            >
                              <div
                                className="confidence-fill"
                                style={{
                                  width: `${Math.max(4, Math.min(100, pct))}%`,
                                }}
                              />
                            </div>
                          )}

                          {item.reasons && item.reasons.length > 0 && (
                            <ul className="support-meta-list">
                              {item.reasons.map((reason, idx) => (
                                <li key={idx}>{reason}</li>
                              ))}
                            </ul>
                          )}
                          <div style={{ marginTop: "0.65rem" }}>
                            <Link
                              to={`/farmer/crops?crop=${encodeURIComponent(
                                formatCropName(item.crop)
                              )}${plotId ? `&plotId=${plotId}` : ""}`}
                              className="ui-btn ui-btn-secondary"
                            >
                              Plant {formatCropName(item.crop)} →
                            </Link>
                          </div>
                        </div>
                      );
                    })}
                  </div>
                </div>
              )}

              {suggestedActions.length > 0 && (
                <div>
                  <strong>Suggested Nutrient Actions:</strong>
                  <ul>
                    {suggestedActions.map((act) => (
                      <li key={act}>{act}</li>
                    ))}
                  </ul>
                </div>
              )}

              {typeof parsedOutput?.schedule_note === "string" && (
                <p style={{ margin: 0 }}>
                  <strong>Schedule Note:</strong> {parsedOutput.schedule_note}
                </p>
              )}

              {rationale.length > 0 && (
                <div>
                  <strong>Rationale:</strong>
                  <ul>
                    {rationale.map((r) => (
                      <li key={r}>{r}</li>
                    ))}
                  </ul>
                </div>
              )}

              {assumptions.length > 0 && (
                <div>
                  <strong>Assumptions:</strong>
                  <ul>
                    {assumptions.map((a) => (
                      <li key={a} className="muted">
                        {a}
                      </li>
                    ))}
                  </ul>
                </div>
              )}

              {(warnings.length > 0 || selectedRec.warningsText) && (
                <div className="ui-alert ui-alert-info">
                  <strong>Warnings:</strong>{" "}
                  {warnings.length > 0
                    ? warnings.join(" | ")
                    : selectedRec.warningsText}
                </div>
              )}

              {typeof parsedOutput?.disclaimer === "string" && (
                <p className="muted" style={{ margin: 0, fontSize: "0.85rem" }}>
                  {parsedOutput.disclaimer}
                </p>
              )}
            </div>
          </Card>
        )}

        <Card
          title="Auditable Recommendation History"
          subtitle="Persisted input snapshots, outputs, model/rule versions, and timestamps"
        >
          <div className="form-stack">
            <SelectInput
              label="Filter by Type"
              value={historyFilter}
              options={[
                { value: "", label: "All Types" },
                { value: "CROP", label: "Crop" },
                { value: "FERTILIZER", label: "Fertilizer" },
                { value: "IRRIGATION", label: "Irrigation" },
              ]}
              onChange={(e) => {
                setHistoryFilter(e.target.value as RecommendationType | "");
                setPage(0);
              }}
            />

            {historyLoading ? (
              <LoadingState message="Loading recommendation history..." />
            ) : historyError ? (
              <ErrorState
                message={historyError}
                onRetry={() => void loadHistory()}
              />
            ) : (
              <>
                <DataTable
                  caption="Recommendation history"
                  columns={historyCols}
                  rows={historyPage?.items ?? []}
                  rowKey={(r) => r.id}
                  emptyTitle="No Recommendations Recorded Yet"
                  emptyDescription="Submit any advisory form above to create an auditable recommendation record."
                />

                {historyPage && historyPage.totalPages > 1 && (
                  <div className="row-gap" style={{ justifyContent: "space-between" }}>
                    <span className="muted">
                      Page {historyPage.page + 1} of {historyPage.totalPages}
                    </span>
                    <div className="row-gap">
                      <Button
                        variant="secondary"
                        disabled={historyPage.page === 0}
                        onClick={() => setPage((p) => Math.max(0, p - 1))}
                      >
                        Previous
                      </Button>
                      <Button
                        variant="secondary"
                        disabled={historyPage.page + 1 >= historyPage.totalPages}
                        onClick={() => setPage((p) => p + 1)}
                      >
                        Next
                      </Button>
                    </div>
                  </div>
                )}
              </>
            )}
          </div>
        </Card>
      </div>
    </WorkspaceLayout>
  );
}

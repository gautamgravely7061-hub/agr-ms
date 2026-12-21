import { useEffect, useState, type FormEvent } from "react";
import { Link } from "react-router-dom";
import { ApiClientError } from "../../api/client";
import { cropApi } from "../../api/cropApi";
import { monitoringApi } from "../../api/monitoringApi";
import { recommendationApi } from "../../api/recommendationApi";
import { soilApi } from "../../api/soilApi";
import {
  FALLBACK_CROPS_PREVIEW,
  FALLBACK_PEST_GUIDES,
  FERTILIZER_STAGE_GUIDES,
} from "../../data/farmerSupportData";
import { useToast } from "../../context/ToastContext";
import type { MasterCropOption } from "../../types/crop";
import type { FarmPlot } from "../../types/farmer";
import type { DiseasePestReference } from "../../types/monitoring";
import type { RecommendationItem } from "../../types/recommendation";
import type { SoilBenchmark } from "../../types/soil";
import {
  Button,
  Card,
  EmptyState,
  SelectInput,
  StatusBadge,
  TextInput,
} from "../ui";

function optNum(raw: string): number | null {
  const t = raw.trim();
  return t === "" ? null : Number(t);
}

interface SupportAdvisoryAndFertilizerSectionProps {
  isFarmer: boolean;
  plots: FarmPlot[];
  showAdvisory: boolean;
  showFertilizer: boolean;
}

export function SupportAdvisoryAndFertilizerSection({
  isFarmer,
  plots,
  showAdvisory,
  showFertilizer,
}: SupportAdvisoryAndFertilizerSectionProps) {
  const { showToast } = useToast();

  // Crop Advisory state
  const [advisorySearch, setAdvisorySearch] = useState("");
  const [seasonFilter, setSeasonFilter] = useState("");
  const [masterCrops, setMasterCrops] = useState<MasterCropOption[]>(
    FALLBACK_CROPS_PREVIEW
  );
  const [pestGuides, setPestGuides] = useState<DiseasePestReference[]>(
    FALLBACK_PEST_GUIDES
  );
  const [advisoryLive, setAdvisoryLive] = useState(false);

  // Fertilizer Guide state
  const [soilBenchmarks, setSoilBenchmarks] = useState<SoilBenchmark[]>([]);
  const [fertPlotId, setFertPlotId] = useState("");
  const [fertCropName, setFertCropName] = useState("Wheat");
  const [fertStage, setFertStage] = useState("Vegetative");
  const [fertSoilType, setFertSoilType] = useState("LOAMY");
  const [fertN, setFertN] = useState("");
  const [fertP, setFertP] = useState("");
  const [fertK, setFertK] = useState("");
  const [fertSubmitting, setFertSubmitting] = useState(false);
  const [fertRec, setFertRec] = useState<RecommendationItem | null>(null);

  useEffect(() => {
    if (!isFarmer) {
      setMasterCrops(FALLBACK_CROPS_PREVIEW);
      setPestGuides(FALLBACK_PEST_GUIDES);
      setSoilBenchmarks([]);
      setAdvisoryLive(false);
      return;
    }

    if (showAdvisory) {
      Promise.all([
        cropApi.listMasterCrops(),
        monitoringApi.searchDiseasesPests("", ""),
      ])
        .then(([cropsRes, kbRes]) => {
          if (cropsRes.length > 0) setMasterCrops(cropsRes);
          if (kbRes.length > 0) setPestGuides(kbRes);
          setAdvisoryLive(true);
        })
        .catch(() => {
          setAdvisoryLive(false);
        });
    }

    if (showFertilizer) {
      soilApi
        .listBenchmarks()
        .then(setSoilBenchmarks)
        .catch(() => {
          // Benchmarks remain optional
        });
    }
  }, [isFarmer, showAdvisory, showFertilizer]);

  const filteredCrops = masterCrops.filter((c) => {
    const matchSeason =
      !seasonFilter ||
      (c.typicalSeason ?? "").toUpperCase() === seasonFilter.toUpperCase();
    const q = advisorySearch.trim().toLowerCase();
    const matchQuery =
      !q ||
      c.cropName.toLowerCase().includes(q) ||
      (c.category ?? "").toLowerCase().includes(q);
    return matchSeason && matchQuery;
  });

  const filteredPestKb = pestGuides.filter((item) => {
    const q = advisorySearch.trim().toLowerCase();
    if (!q) return true;
    return (
      item.name.toLowerCase().includes(q) ||
      (item.affectedCrops ?? "").toLowerCase().includes(q) ||
      (item.symptoms ?? "").toLowerCase().includes(q)
    );
  });

  const handleFertilizerSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!isFarmer) {
      showToast({
        variant: "info",
        title: "Sign in to get tailored backend fertilizer dosage",
      });
      return;
    }
    setFertSubmitting(true);
    try {
      const rec = await recommendationApi.recommendFertilizer({
        plotId: fertPlotId ? Number(fertPlotId) : null,
        cropName: fertCropName.trim() || null,
        growthStage: fertStage || null,
        soilType: fertSoilType || null,
        nitrogen: optNum(fertN),
        phosphorus: optNum(fertP),
        potassium: optNum(fertK),
      });
      setFertRec(rec);
      showToast({
        variant: "success",
        title: "Fertilizer advisory generated",
      });
    } catch (err) {
      showToast({
        variant: "error",
        title: "Fertilizer advisory failed",
        message:
          err instanceof ApiClientError
            ? err.message
            : "Could not calculate fertilizer advice.",
      });
    } finally {
      setFertSubmitting(false);
    }
  };

  return (
    <>
      {showAdvisory && (
        <Card
          title="Crop Advisory & Pest Knowledge Base"
          subtitle="Seasonal sowing windows, crop durations, and preventive disease/pest guidance."
          action={
            <div className="row-gap">
              <StatusBadge tone={advisoryLive ? "success" : "neutral"}>
                {advisoryLive ? "Live Master Catalog" : "Reference Preview"}
              </StatusBadge>
              {isFarmer && (
                <Link to="/farmer/monitoring" className="ui-btn ui-btn-secondary">
                  Open Field Monitoring
                </Link>
              )}
            </div>
          }
        >
          <div className="form-stack">
            <div className="form-grid">
              <TextInput
                label="Search Crop, Disease, or Pest"
                placeholder="e.g. Rice, Wheat, Blight, Aphids..."
                value={advisorySearch}
                onChange={(e) => setAdvisorySearch(e.target.value)}
              />
              <SelectInput
                label="Filter by Season"
                value={seasonFilter}
                onChange={(e) => setSeasonFilter(e.target.value)}
                options={[
                  { value: "", label: "All Seasons" },
                  { value: "KHARIF", label: "Kharif" },
                  { value: "RABI", label: "Rabi" },
                  { value: "ZAID", label: "Zaid" },
                  { value: "PERENNIAL", label: "Perennial" },
                ]}
              />
            </div>

            {filteredCrops.length === 0 ? (
              <EmptyState
                title="No matching crops in catalog"
                description="Try clearing the search query or changing the season filter."
              />
            ) : (
              <div className="grid-cards">
                {filteredCrops.slice(0, 6).map((crop) => (
                  <div key={crop.id} className="support-subcard">
                    <div className="row-gap" style={{ justifyContent: "space-between" }}>
                      <strong>{crop.cropName}</strong>
                      <StatusBadge tone="primary">
                        {crop.typicalSeason ?? "General"}
                      </StatusBadge>
                    </div>
                    <p className="muted" style={{ margin: "0.4rem 0 0", fontSize: "0.86rem" }}>
                      Category: {crop.category ?? "Crop"} • Typical cycle:{" "}
                      {crop.typicalDurationDays ? `${crop.typicalDurationDays} days` : "Varies"}
                    </p>
                  </div>
                ))}
              </div>
            )}

            <div>
              <div className="ui-field-label" style={{ marginBottom: "0.5rem" }}>
                Disease &amp; Pest Preventive Checklist
              </div>
              {filteredPestKb.length === 0 ? (
                <p className="muted">No matching disease/pest guidance found.</p>
              ) : (
                <div className="grid-cards">
                  {filteredPestKb.slice(0, 4).map((entry) => (
                    <div key={entry.id} className="support-subcard">
                      <div className="row-gap" style={{ justifyContent: "space-between" }}>
                        <strong>{entry.name}</strong>
                        <StatusBadge
                          tone={entry.entryType === "DISEASE" ? "warning" : "error"}
                        >
                          {entry.entryType}
                        </StatusBadge>
                      </div>
                      <p className="muted" style={{ margin: "0.35rem 0 0", fontSize: "0.84rem" }}>
                        <strong>Crops:</strong> {entry.affectedCrops ?? "Multiple"}
                      </p>
                      <p className="muted" style={{ margin: "0.25rem 0 0", fontSize: "0.84rem" }}>
                        <strong>Symptoms:</strong> {entry.symptoms ?? "Observe leaf/stem health."}
                      </p>
                      <p className="muted" style={{ margin: "0.25rem 0 0", fontSize: "0.84rem" }}>
                        <strong>Prevention:</strong> {entry.preventiveMeasures ?? "Follow field hygiene."}
                      </p>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </Card>
      )}

      {showFertilizer && (
        <Card
          title="Fertilizer & Soil Nutrition Guide"
          subtitle="Stage-wise NPK timing plus direct backend soil benchmark & fertilizer dosage advice."
          action={
            <div className="row-gap">
              <StatusBadge tone={isFarmer ? "success" : "neutral"}>
                {isFarmer ? "Soil & Fertilizer API" : "Stage Guide"}
              </StatusBadge>
              {isFarmer && (
                <Link to="/farmer/soil" className="ui-btn ui-btn-secondary">
                  Manage Soil Readings
                </Link>
              )}
            </div>
          }
        >
          <div className="form-stack">
            <div className="grid-cards">
              {FERTILIZER_STAGE_GUIDES.map((guide) => (
                <div key={guide.stage} className="support-subcard">
                  <div className="row-gap" style={{ justifyContent: "space-between" }}>
                    <strong>{guide.stage}</strong>
                    <StatusBadge tone="primary">{guide.recommendedInputs}</StatusBadge>
                  </div>
                  <p style={{ margin: "0.45rem 0 0.2rem", fontSize: "0.86rem", fontWeight: 600 }}>
                    Focus: {guide.focusNutrients}
                  </p>
                  <p className="muted" style={{ margin: 0, fontSize: "0.85rem" }}>
                    {guide.guidance}
                  </p>
                </div>
              ))}
            </div>

            {isFarmer && soilBenchmarks.length > 0 && (
              <div>
                <div className="ui-field-label" style={{ marginBottom: "0.45rem" }}>
                  Backend Soil Reference Benchmarks
                </div>
                <div className="grid-cards">
                  {soilBenchmarks.slice(0, 4).map((b) => (
                    <div key={b.id} className="support-subcard">
                      <strong>{b.soilType}</strong>
                      <p className="muted" style={{ margin: "0.3rem 0 0", fontSize: "0.84rem" }}>
                        pH: {b.idealPhMin ?? "—"}–{b.idealPhMax ?? "—"} • N:{" "}
                        {b.idealNMin ?? "—"}–{b.idealNMax ?? "—"} • P:{" "}
                        {b.idealPMin ?? "—"}–{b.idealPMax ?? "—"} • K:{" "}
                        {b.idealKMin ?? "—"}–{b.idealKMax ?? "—"} kg/ha
                      </p>
                    </div>
                  ))}
                </div>
              </div>
            )}

            <div className="support-subcard">
              <div className="row-gap" style={{ justifyContent: "space-between", marginBottom: "0.6rem" }}>
                <strong>
                  {isFarmer
                    ? "Interactive Backend Fertilizer Advisory"
                    : "Fertilizer Dosage Request (Farmer Sign-In Required)"}
                </strong>
                {!isFarmer && (
                  <Link to="/login" className="ui-btn ui-btn-secondary">
                    Sign In to Calculate
                  </Link>
                )}
              </div>

              {isFarmer ? (
                <form onSubmit={handleFertilizerSubmit} className="form-stack">
                  <div className="form-grid">
                    <SelectInput
                      label="Plot (Optional)"
                      value={fertPlotId}
                      onChange={(e) => setFertPlotId(e.target.value)}
                      options={[
                        { value: "", label: "Manual soil values" },
                        ...plots.map((p) => ({
                          value: String(p.id),
                          label: p.plotName,
                        })),
                      ]}
                    />
                    <TextInput
                      label="Crop Name"
                      value={fertCropName}
                      onChange={(e) => setFertCropName(e.target.value)}
                    />
                    <SelectInput
                      label="Growth Stage"
                      value={fertStage}
                      onChange={(e) => setFertStage(e.target.value)}
                      options={[
                        { value: "Basal", label: "Basal / Sowing" },
                        { value: "Vegetative", label: "Vegetative" },
                        { value: "Flowering", label: "Flowering" },
                        { value: "Fruiting", label: "Fruiting / Grain Fill" },
                      ]}
                    />
                    <SelectInput
                      label="Soil Type"
                      value={fertSoilType}
                      onChange={(e) => setFertSoilType(e.target.value)}
                      options={[
                        { value: "LOAMY", label: "Loamy" },
                        { value: "CLAY", label: "Clay" },
                        { value: "SANDY", label: "Sandy" },
                        { value: "ALLUVIAL", label: "Alluvial" },
                      ]}
                    />
                    <TextInput
                      label="Nitrogen (kg/ha)"
                      type="number"
                      placeholder="Leave blank if unmeasured"
                      value={fertN}
                      onChange={(e) => setFertN(e.target.value)}
                    />
                    <TextInput
                      label="Phosphorus (kg/ha)"
                      type="number"
                      placeholder="Leave blank if unmeasured"
                      value={fertP}
                      onChange={(e) => setFertP(e.target.value)}
                    />
                    <TextInput
                      label="Potassium (kg/ha)"
                      type="number"
                      placeholder="Leave blank if unmeasured"
                      value={fertK}
                      onChange={(e) => setFertK(e.target.value)}
                    />
                  </div>
                  <div className="row-gap">
                    <Button type="submit" loading={fertSubmitting}>
                      Get Fertilizer Recommendation
                    </Button>
                  </div>
                </form>
              ) : (
                <p className="muted" style={{ margin: 0, fontSize: "0.88rem" }}>
                  Once signed in as a farmer, your latest lab or sensor NPK readings
                  automatically feed into the backend fertilizer engine while keeping
                  unmeasured nutrients safely as null rather than zero.
                </p>
              )}

              {fertRec && (
                <div className="ui-alert ui-alert-success" style={{ marginTop: "0.75rem" }}>
                  <strong>{fertRec.modelVersion}:</strong>{" "}
                  {fertRec.summaryText ?? "Fertilizer advisory saved."}
                </div>
              )}
            </div>
          </div>
        </Card>
      )}
    </>
  );
}

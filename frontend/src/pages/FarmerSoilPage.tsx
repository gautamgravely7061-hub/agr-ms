import { useCallback, useEffect, useState, type FormEvent } from "react";
import { Link } from "react-router-dom";
import { ApiClientError } from "../api/client";
import { farmerApi } from "../api/farmerApi";
import { soilApi } from "../api/soilApi";
import {
  Button,
  Card,
  DataTable,
  EmptyState,
  ErrorState,
  LoadingState,
  SelectInput,
  StatusBadge,
  TextArea,
  TextInput,
  type DataColumn,
} from "../components/ui";
import { useToast } from "../context/ToastContext";
import { WorkspaceLayout } from "../layouts/WorkspaceLayout";
import type { FarmPlot } from "../types/farmer";
import type {
  PlotSoilOverview,
  SoilBenchmark,
  SoilReading,
  SoilReadingSource,
} from "../types/soil";

function formatValue(val: number | null, unit = ""): string {
  return val !== null && val !== undefined ? `${val}${unit}` : "Not measured";
}

function formatDelta(delta: number | null, unit = ""): string {
  if (delta === null || delta === undefined) return "—";
  const sign = delta > 0 ? "+" : "";
  return `${sign}${delta}${unit}`;
}

function parseOptionalNumber(raw: string): number | null {
  const trimmed = raw.trim();
  return trimmed === "" ? null : Number(trimmed);
}

export function FarmerSoilPage() {
  const { showToast } = useToast();
  const [plots, setPlots] = useState<FarmPlot[]>([]);
  const [benchmarks, setBenchmarks] = useState<SoilBenchmark[]>([]);
  const [selectedPlotId, setSelectedPlotId] = useState<number | null>(null);
  const [overview, setOverview] = useState<PlotSoilOverview | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Profile form
  const [soilType, setSoilType] = useState("LOAMY");
  const [baselineMoisture, setBaselineMoisture] = useState("");
  const [profileNotes, setProfileNotes] = useState("");
  const [savingProfile, setSavingProfile] = useState(false);

  // Reading form
  const [ph, setPh] = useState("");
  const [nitrogen, setNitrogen] = useState("");
  const [phosphorus, setPhosphorus] = useState("");
  const [potassium, setPotassium] = useState("");
  const [moisture, setMoisture] = useState("");
  const [source, setSource] = useState<SoilReadingSource>("LAB");
  const [labReference, setLabReference] = useState("");
  const [measuredAt, setMeasuredAt] = useState(() =>
    new Date().toISOString().slice(0, 16)
  );
  const [readingNotes, setReadingNotes] = useState("");
  const [savingReading, setSavingReading] = useState(false);

  const loadPlotSoil = useCallback(async (plotId: number) => {
    setLoading(true);
    setError(null);
    try {
      const data = await soilApi.getPlotSoil(plotId);
      setOverview(data);
      if (data.soilProfile) {
        setSoilType(data.soilProfile.soilType);
        setBaselineMoisture(
          data.soilProfile.baselineMoisturePct !== null
            ? String(data.soilProfile.baselineMoisturePct)
            : ""
        );
        setProfileNotes(data.soilProfile.notes ?? "");
      } else {
        setBaselineMoisture("");
        setProfileNotes("");
      }
    } catch (err) {
      setError(
        err instanceof ApiClientError ? err.message : "Failed to load soil data."
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    Promise.all([farmerApi.listPlots(), soilApi.listBenchmarks()])
      .then(([plotList, refList]) => {
        setPlots(plotList);
        setBenchmarks(refList);
        if (plotList.length > 0) {
          setSelectedPlotId(plotList[0].id);
          void loadPlotSoil(plotList[0].id);
        } else {
          setLoading(false);
        }
      })
      .catch((err) => {
        setError(
          err instanceof ApiClientError ? err.message : "Failed to initialize soil view."
        );
        setLoading(false);
      });
  }, [loadPlotSoil]);

  const handleSelectPlot = (nextId: number) => {
    setSelectedPlotId(nextId);
    void loadPlotSoil(nextId);
  };

  const handleSaveProfile = async (e: FormEvent) => {
    e.preventDefault();
    if (selectedPlotId === null) return;
    setSavingProfile(true);
    try {
      const matchedRef = benchmarks.find((b) => b.soilType === soilType);
      await soilApi.upsertSoilProfile(selectedPlotId, {
        soilType,
        soilReferenceId: matchedRef?.id ?? null,
        baselineMoisturePct: parseOptionalNumber(baselineMoisture),
        notes: profileNotes || null,
      });
      showToast({ variant: "success", title: "Soil profile saved" });
      await loadPlotSoil(selectedPlotId);
    } catch (err) {
      showToast({
        variant: "error",
        title: "Save failed",
        message:
          err instanceof ApiClientError ? err.message : "Could not save soil profile.",
      });
    } finally {
      setSavingProfile(false);
    }
  };

  const handleAddReading = async (e: FormEvent) => {
    e.preventDefault();
    if (selectedPlotId === null) return;
    setSavingReading(true);
    try {
      await soilApi.addSoilReading(selectedPlotId, {
        ph: parseOptionalNumber(ph),
        nitrogenKgHa: parseOptionalNumber(nitrogen),
        phosphorusKgHa: parseOptionalNumber(phosphorus),
        potassiumKgHa: parseOptionalNumber(potassium),
        moisturePct: parseOptionalNumber(moisture),
        source,
        labReference: labReference || null,
        measuredAt: new Date(measuredAt).toISOString(),
        notes: readingNotes || null,
      });
      setPh("");
      setNitrogen("");
      setPhosphorus("");
      setPotassium("");
      setMoisture("");
      setLabReference("");
      setReadingNotes("");
      showToast({ variant: "success", title: "Soil reading logged" });
      await loadPlotSoil(selectedPlotId);
    } catch (err) {
      showToast({
        variant: "error",
        title: "Failed to log reading",
        message:
          err instanceof ApiClientError ? err.message : "Could not add soil reading.",
      });
    } finally {
      setSavingReading(false);
    }
  };

  const handleDeleteReading = async (readingId: number) => {
    if (selectedPlotId === null) return;
    try {
      await soilApi.deleteSoilReading(selectedPlotId, readingId);
      showToast({ variant: "success", title: "Reading deleted" });
      await loadPlotSoil(selectedPlotId);
    } catch (err) {
      showToast({
        variant: "error",
        title: "Delete failed",
        message: err instanceof ApiClientError ? err.message : "Delete failed.",
      });
    }
  };

  const readingColumns: DataColumn<SoilReading>[] = [
    {
      key: "measuredAt",
      header: "Measured",
      render: (r) => new Date(r.measuredAt).toLocaleString(),
    },
    {
      key: "source",
      header: "Source",
      render: (r) => <StatusBadge tone="primary">{r.source}</StatusBadge>,
    },
    { key: "ph", header: "pH", render: (r) => formatValue(r.ph) },
    { key: "n", header: "N (kg/ha)", render: (r) => formatValue(r.nitrogenKgHa) },
    { key: "p", header: "P (kg/ha)", render: (r) => formatValue(r.phosphorusKgHa) },
    { key: "k", header: "K (kg/ha)", render: (r) => formatValue(r.potassiumKgHa) },
    { key: "moisture", header: "Moisture", render: (r) => formatValue(r.moisturePct, "%") },
    {
      key: "actions",
      header: "Actions",
      render: (r) => (
        <Button variant="danger" onClick={() => void handleDeleteReading(r.id)}>
          Delete
        </Button>
      ),
    },
  ];

  const activeBenchmark =
    overview?.soilProfile?.referenceBenchmark ??
    benchmarks.find((b) => b.soilType === soilType) ??
    null;

  return (
    <WorkspaceLayout title="Soil Management">
      {plots.length === 0 && !loading ? (
        <Card title="Soil Profiles & Readings">
          <EmptyState
            title="No Farm Plots Found"
            description="Create a farm plot in My Profile before recording soil composition and NPK tests."
            action={
              <Link to="/farmer/profile" className="ui-btn ui-btn-primary">
                Add Farm Plot
              </Link>
            }
          />
        </Card>
      ) : (
        <div className="form-stack">
          <Card title="Select Farm Plot">
            <SelectInput
              label="Plot"
              value={selectedPlotId != null ? String(selectedPlotId) : ""}
              options={plots.map((p) => ({
                value: String(p.id),
                label: `${p.plotName} (${p.areaValue} ${p.areaUnit})`,
              }))}
              onChange={(e) => handleSelectPlot(Number(e.target.value))}
            />
          </Card>

          {loading ? (
            <LoadingState message="Loading soil profile and readings..." />
          ) : error ? (
            <ErrorState
              message={error}
              onRetry={() => selectedPlotId && void loadPlotSoil(selectedPlotId)}
            />
          ) : (
            <>
              <Card
                title="Soil Profile"
                subtitle={
                  overview
                    ? `Plot: ${overview.plotName}`
                    : undefined
                }
                action={
                  overview?.soilProfile ? (
                    <StatusBadge tone="success">
                      {overview.soilProfile.soilType}
                    </StatusBadge>
                  ) : (
                    <StatusBadge tone="warning">PROFILE NOT SET</StatusBadge>
                  )
                }
              >
                <form onSubmit={handleSaveProfile} className="form-stack">
                  <div className="form-grid">
                    <SelectInput
                      label="Soil Type"
                      required
                      value={soilType}
                      options={
                        benchmarks.length > 0
                          ? benchmarks.map((b) => ({
                              value: b.soilType,
                              label: b.soilType,
                            }))
                          : [
                              { value: "ALLUVIAL", label: "ALLUVIAL" },
                              { value: "BLACK", label: "BLACK" },
                              { value: "RED", label: "RED" },
                              { value: "SANDY", label: "SANDY" },
                              { value: "LOAMY", label: "LOAMY" },
                            ]
                      }
                      onChange={(e) => setSoilType(e.target.value)}
                    />
                    <TextInput
                      label="Baseline Moisture (%)"
                      type="number"
                      step="0.01"
                      min="0"
                      max="100"
                      hint="Leave blank if unmeasured (0 is treated as 0%)"
                      value={baselineMoisture}
                      onChange={(e) => setBaselineMoisture(e.target.value)}
                    />
                  </div>

                  {activeBenchmark && (
                    <div className="ui-alert ui-alert-info">
                      <strong>{activeBenchmark.soilType} Reference:</strong>{" "}
                      {activeBenchmark.description ?? "Reference soil class."} |
                      Water retention: {activeBenchmark.waterRetentionClass ?? "—"} |
                      Ideal pH: {activeBenchmark.idealPhMin ?? "—"}–
                      {activeBenchmark.idealPhMax ?? "—"}
                    </div>
                  )}

                  <TextArea
                    label="Soil Notes"
                    rows={2}
                    value={profileNotes}
                    onChange={(e) => setProfileNotes(e.target.value)}
                  />

                  <div>
                    <Button type="submit" loading={savingProfile}>
                      Save Soil Profile
                    </Button>
                  </div>
                </form>
              </Card>

              <Card
                title="Latest Soil Values & Trends"
                subtitle={
                  overview?.trendSummary
                    ? `Compared to reading on ${new Date(
                        overview.trendSummary.comparedToMeasuredAt
                      ).toLocaleDateString()}`
                    : "Missing values are shown as 'Not measured' rather than 0"
                }
              >
                {overview?.latestReading ? (
                  <div className="grid-cards">
                    <div>
                      <strong>pH:</strong> {formatValue(overview.latestReading.ph)}{" "}
                      <span className="muted">
                        ({formatDelta(overview.trendSummary?.phDelta ?? null)})
                      </span>
                    </div>
                    <div>
                      <strong>Nitrogen (N):</strong>{" "}
                      {formatValue(overview.latestReading.nitrogenKgHa, " kg/ha")}{" "}
                      <span className="muted">
                        ({formatDelta(overview.trendSummary?.nitrogenDelta ?? null, " kg/ha")})
                      </span>
                    </div>
                    <div>
                      <strong>Phosphorus (P):</strong>{" "}
                      {formatValue(overview.latestReading.phosphorusKgHa, " kg/ha")}{" "}
                      <span className="muted">
                        ({formatDelta(overview.trendSummary?.phosphorusDelta ?? null, " kg/ha")})
                      </span>
                    </div>
                    <div>
                      <strong>Potassium (K):</strong>{" "}
                      {formatValue(overview.latestReading.potassiumKgHa, " kg/ha")}{" "}
                      <span className="muted">
                        ({formatDelta(overview.trendSummary?.potassiumDelta ?? null, " kg/ha")})
                      </span>
                    </div>
                    <div>
                      <strong>Moisture:</strong>{" "}
                      {formatValue(overview.latestReading.moisturePct, "%")}{" "}
                      <span className="muted">
                        ({formatDelta(overview.trendSummary?.moistureDelta ?? null, "%")})
                      </span>
                    </div>
                  </div>
                ) : (
                  <EmptyState
                    title="No Soil Readings Yet"
                    description="Save the plot's soil profile above, then log lab, manual, or sensor readings below."
                  />
                )}
              </Card>

              <Card
                title="Log Soil Test Reading"
                subtitle="Leave any unmeasured parameter blank so it stays distinct from zero."
              >
                {!overview?.soilProfile ? (
                  <EmptyState
                    title="Soil Profile Required First"
                    description="Save the Soil Profile above before recording soil test readings for this plot."
                  />
                ) : (
                  <form onSubmit={handleAddReading} className="form-stack">
                    <div className="form-grid">
                      <TextInput
                        label="Soil pH (0–14)"
                        type="number"
                        step="0.01"
                        min="0"
                        max="14"
                        value={ph}
                        onChange={(e) => setPh(e.target.value)}
                      />
                      <TextInput
                        label="Nitrogen (kg/ha)"
                        type="number"
                        step="0.01"
                        min="0"
                        value={nitrogen}
                        onChange={(e) => setNitrogen(e.target.value)}
                      />
                      <TextInput
                        label="Phosphorus (kg/ha)"
                        type="number"
                        step="0.01"
                        min="0"
                        value={phosphorus}
                        onChange={(e) => setPhosphorus(e.target.value)}
                      />
                    </div>

                    <div className="form-grid">
                      <TextInput
                        label="Potassium (kg/ha)"
                        type="number"
                        step="0.01"
                        min="0"
                        value={potassium}
                        onChange={(e) => setPotassium(e.target.value)}
                      />
                      <TextInput
                        label="Moisture (%)"
                        type="number"
                        step="0.01"
                        min="0"
                        max="100"
                        value={moisture}
                        onChange={(e) => setMoisture(e.target.value)}
                      />
                      <SelectInput
                        label="Source"
                        required
                        value={source}
                        options={[
                          { value: "LAB", label: "Lab Test" },
                          { value: "MANUAL", label: "Manual Entry" },
                          { value: "SENSOR", label: "Field Sensor" },
                        ]}
                        onChange={(e) =>
                          setSource(e.target.value as SoilReadingSource)
                        }
                      />
                    </div>

                    <div className="form-grid">
                      <TextInput
                        label="Test Date & Time"
                        type="datetime-local"
                        required
                        value={measuredAt}
                        onChange={(e) => setMeasuredAt(e.target.value)}
                      />
                      <TextInput
                        label="Lab / Sensor Reference"
                        value={labReference}
                        onChange={(e) => setLabReference(e.target.value)}
                      />
                    </div>

                    <TextArea
                      label="Notes"
                      rows={2}
                      value={readingNotes}
                      onChange={(e) => setReadingNotes(e.target.value)}
                    />

                    <div>
                      <Button type="submit" loading={savingReading}>
                        Save Reading
                      </Button>
                    </div>
                  </form>
                )}
              </Card>

              <Card title="Soil Test History">
                <DataTable
                  caption="Soil reading history"
                  columns={readingColumns}
                  rows={overview?.readings ?? []}
                  rowKey={(r) => r.id}
                  emptyTitle="No Historical Readings"
                  emptyDescription="Logged soil tests will appear chronologically here."
                />
              </Card>
            </>
          )}
        </div>
      )}
    </WorkspaceLayout>
  );
}

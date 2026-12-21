import { useCallback, useEffect, useState, type FormEvent } from "react";
import { Link } from "react-router-dom";
import { ApiClientError } from "../api/client";
import { cropApi } from "../api/cropApi";
import { farmerApi } from "../api/farmerApi";
import {
  AiSparkIcon,
  Button,
  Card,
  CropIcon,
  DataTable,
  EmptyState,
  ErrorState,
  LoadingState,
  SelectInput,
  SoilIcon,
  StatusBadge,
  TextArea,
  TextInput,
  WeatherIcon,
  type DataColumn,
} from "../components/ui";
import { useToast } from "../context/ToastContext";
import { WorkspaceLayout } from "../layouts/WorkspaceLayout";
import type { CropSummary } from "../types/crop";
import type { AreaUnit, FarmPlot } from "../types/farmer";

const AREA_UNITS: { value: AreaUnit; label: string }[] = [
  { value: "ACRE", label: "Acre" },
  { value: "HECTARE", label: "Hectare" },
  { value: "SQ_METER", label: "Sq. Meter" },
];

export function FarmerPlotsPage() {
  const { showToast } = useToast();
  const [plots, setPlots] = useState<FarmPlot[]>([]);
  const [crops, setCrops] = useState<CropSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Plot form state
  const [editingPlotId, setEditingPlotId] = useState<number | null>(null);
  const [plotName, setPlotName] = useState("");
  const [areaValue, setAreaValue] = useState("");
  const [areaUnit, setAreaUnit] = useState<AreaUnit>("ACRE");
  const [irrigationSource, setIrrigationSource] = useState("");
  const [latitude, setLatitude] = useState("");
  const [longitude, setLongitude] = useState("");
  const [plotNotes, setPlotNotes] = useState("");
  const [savingPlot, setSavingPlot] = useState(false);

  const loadPlotsAndCrops = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [plotList, cropPage] = await Promise.all([
        farmerApi.listPlots(),
        cropApi.listCrops({ page: 0, size: 100 }),
      ]);
      setPlots(plotList);
      setCrops(cropPage.items);
    } catch (err) {
      setError(
        err instanceof ApiClientError
          ? err.message
          : "Failed to load farm plots."
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadPlotsAndCrops();
  }, [loadPlotsAndCrops]);

  const resetPlotForm = () => {
    setEditingPlotId(null);
    setPlotName("");
    setAreaValue("");
    setAreaUnit("ACRE");
    setIrrigationSource("");
    setLatitude("");
    setLongitude("");
    setPlotNotes("");
  };

  const startEditPlot = (plot: FarmPlot) => {
    setEditingPlotId(plot.id);
    setPlotName(plot.plotName);
    setAreaValue(String(plot.areaValue));
    setAreaUnit(plot.areaUnit);
    setIrrigationSource(plot.irrigationSource ?? "");
    setLatitude(plot.latitude != null ? String(plot.latitude) : "");
    setLongitude(plot.longitude != null ? String(plot.longitude) : "");
    setPlotNotes(plot.notes ?? "");
  };

  const handleSavePlot = async (e: FormEvent) => {
    e.preventDefault();
    if (!plotName.trim()) {
      showToast({
        variant: "error",
        title: "Plot name required",
        message: "Please enter a name for your farm plot.",
      });
      return;
    }
    const parsedArea = Number(areaValue);
    if (!Number.isFinite(parsedArea) || parsedArea <= 0) {
      showToast({
        variant: "error",
        title: "Invalid area",
        message: "Area must be greater than 0.",
      });
      return;
    }

    setSavingPlot(true);
    try {
      const payload = {
        plotName: plotName.trim(),
        areaValue: parsedArea,
        areaUnit,
        latitude: latitude.trim() ? Number(latitude) : null,
        longitude: longitude.trim() ? Number(longitude) : null,
        irrigationSource: irrigationSource.trim() || null,
        notes: plotNotes.trim() || null,
      };
      if (editingPlotId !== null) {
        await farmerApi.updatePlot(editingPlotId, payload);
        showToast({ variant: "success", title: "Farm plot updated" });
      } else {
        await farmerApi.createPlot(payload);
        showToast({ variant: "success", title: "New farm plot saved" });
      }
      resetPlotForm();
      await loadPlotsAndCrops();
    } catch (err) {
      showToast({
        variant: "error",
        title: "Could not save plot",
        message:
          err instanceof ApiClientError ? err.message : "Plot save failed.",
      });
    } finally {
      setSavingPlot(false);
    }
  };

  const handleDeletePlot = async (id: number) => {
    try {
      await farmerApi.deletePlot(id);
      if (editingPlotId === id) resetPlotForm();
      showToast({ variant: "success", title: "Farm plot removed" });
      await loadPlotsAndCrops();
    } catch (err) {
      showToast({
        variant: "error",
        title: "Cannot delete plot",
        message:
          err instanceof ApiClientError
            ? err.message
            : "Delete failed (remove linked crops first if restricted).",
      });
    }
  };

  const totalAcresApprox = plots.reduce((sum, p) => {
    if (p.areaUnit === "ACRE") return sum + p.areaValue;
    if (p.areaUnit === "HECTARE") return sum + p.areaValue * 2.47105;
    return sum + p.areaValue / 4046.86;
  }, 0);

  const plotsWithCoords = plots.filter(
    (p) => p.latitude != null && p.longitude != null
  ).length;

  const activeCropsForPlot = (pid: number) =>
    crops.filter((c) => c.plotId === pid && c.status === "ACTIVE").length;

  const totalCropsForPlot = (pid: number) =>
    crops.filter((c) => c.plotId === pid).length;

  const columns: DataColumn<FarmPlot>[] = [
    {
      key: "plotName",
      header: "Plot Name",
      render: (p) => (
        <div>
          <strong>{p.plotName}</strong>
          {p.notes && (
            <div className="muted" style={{ fontSize: "0.82rem" }}>
              {p.notes}
            </div>
          )}
        </div>
      ),
    },
    {
      key: "area",
      header: "Area",
      render: (p) => `${p.areaValue} ${p.areaUnit}`,
    },
    {
      key: "irrigation",
      header: "Irrigation Source",
      render: (p) => p.irrigationSource ?? "—",
    },
    {
      key: "crops",
      header: "Crops",
      render: (p) => (
        <StatusBadge tone={activeCropsForPlot(p.id) > 0 ? "success" : "neutral"}>
          {activeCropsForPlot(p.id)} active / {totalCropsForPlot(p.id)} total
        </StatusBadge>
      ),
    },
    {
      key: "coords",
      header: "GPS Coordinates",
      render: (p) =>
        p.latitude != null && p.longitude != null
          ? `${p.latitude}, ${p.longitude}`
          : "Uses Profile Location",
    },
    {
      key: "actions",
      header: "Actions & Modules",
      render: (p) => (
        <div className="row-gap" style={{ gap: "0.45rem" }}>
          <Link
            to={`/farmer/recommendations?mode=CROP&plotId=${p.id}`}
            className="ui-btn ui-btn-gold"
          >
            Smart Crop AI
          </Link>
          <Button variant="secondary" onClick={() => startEditPlot(p)}>
            Edit
          </Button>
          <Button
            variant="danger"
            onClick={() => void handleDeletePlot(p.id)}
          >
            Delete
          </Button>
        </div>
      ),
    },
  ];

  return (
    <WorkspaceLayout title="My Farm Plots">
      {loading ? (
        <LoadingState message="Loading your farm plots from database..." />
      ) : error ? (
        <ErrorState message={error} onRetry={() => void loadPlotsAndCrops()} />
      ) : (
        <div className="form-stack" style={{ gap: "1.25rem" }}>
          <div className="grid-cards">
            <Card title="Registered Plots" subtitle="Saved in MySQL farm registry">
              <div className="kpi-value-lg">{plots.length}</div>
              <div className="muted" style={{ marginTop: "0.35rem" }}>
                Total managed area ≈ {totalAcresApprox.toFixed(2)} acres
              </div>
            </Card>
            <Card title="Active Crop Cycles" subtitle="Currently planted on your plots">
              <div className="kpi-value-lg">
                {crops.filter((c) => c.status === "ACTIVE").length}
              </div>
              <div className="muted" style={{ marginTop: "0.35rem" }}>
                Across {crops.length} total crop record(s)
              </div>
            </Card>
            <Card title="Plot GPS Coverage" subtitle="Plot-level weather accuracy">
              <div className="kpi-value-lg">
                {plotsWithCoords}/{plots.length}
              </div>
              <div className="muted" style={{ marginTop: "0.35rem" }}>
                Plots without GPS inherit your{" "}
                <Link to="/farmer/profile">Profile location</Link>
              </div>
            </Card>
          </div>

          <Card
            title={editingPlotId ? "Edit Farm Plot" : "Add New Farm Plot"}
            subtitle="Save field dimensions, irrigation water source, and optional GPS coordinates."
          >
            <form onSubmit={handleSavePlot} className="form-stack">
              <div className="form-grid">
                <TextInput
                  label="Plot Name"
                  required
                  value={plotName}
                  onChange={(e) => setPlotName(e.target.value)}
                  placeholder="e.g., North River Block"
                />
                <TextInput
                  label="Area Value"
                  type="number"
                  step="0.01"
                  min="0.01"
                  required
                  value={areaValue}
                  onChange={(e) => setAreaValue(e.target.value)}
                  placeholder="e.g., 3.5"
                />
                <SelectInput
                  label="Area Unit"
                  value={areaUnit}
                  options={AREA_UNITS}
                  onChange={(e) => setAreaUnit(e.target.value as AreaUnit)}
                />
                <TextInput
                  label="Irrigation Source"
                  value={irrigationSource}
                  onChange={(e) => setIrrigationSource(e.target.value)}
                  placeholder="e.g., Drip, Canal, Borewell"
                />
              </div>

              <div className="form-grid">
                <TextInput
                  label="Plot Latitude (Optional)"
                  type="number"
                  step="0.000001"
                  min="-90"
                  max="90"
                  value={latitude}
                  onChange={(e) => setLatitude(e.target.value)}
                  placeholder="e.g., 19.9975"
                />
                <TextInput
                  label="Plot Longitude (Optional)"
                  type="number"
                  step="0.000001"
                  min="-180"
                  max="180"
                  value={longitude}
                  onChange={(e) => setLongitude(e.target.value)}
                  placeholder="e.g., 73.7898"
                />
              </div>

              <TextArea
                label="Field Notes"
                rows={2}
                value={plotNotes}
                onChange={(e) => setPlotNotes(e.target.value)}
                placeholder="Soil drainage, slope, boundary landmarks, or crop rotation notes"
              />

              <div className="row-gap">
                <Button type="submit" loading={savingPlot}>
                  {editingPlotId ? "Update Farm Plot" : "Save Farm Plot"}
                </Button>
                {editingPlotId && (
                  <Button
                    type="button"
                    variant="secondary"
                    onClick={resetPlotForm}
                  >
                    Cancel Edit
                  </Button>
                )}
              </div>
            </form>
          </Card>

          <Card
            title={`My Farm Plots (${plots.length})`}
            subtitle="Jump directly from any plot into Crops, Soil Health, Weather, or Smart Crop AI."
          >
            {plots.length === 0 ? (
              <EmptyState
                title="No Farm Plots Registered Yet"
                description="Use the form above to add your first plot so you can track crops, soil tests, irrigation schedules, and AI advisories."
              />
            ) : (
              <div className="form-stack" style={{ gap: "1.25rem" }}>
                <div className="dashboard-service-grid">
                  {plots.map((plot) => (
                    <div key={plot.id} className="support-subcard">
                      <div
                        className="row-gap"
                        style={{ justifyContent: "space-between" }}
                      >
                        <strong style={{ fontSize: "1.05rem", color: "var(--color-primary-700)" }}>
                          {plot.plotName}
                        </strong>
                        <StatusBadge tone="primary">
                          {plot.areaValue} {plot.areaUnit}
                        </StatusBadge>
                      </div>
                      <p className="muted" style={{ margin: "0.45rem 0", fontSize: "0.86rem" }}>
                        Irrigation: {plot.irrigationSource ?? "Not specified"} •{" "}
                        Active Crops: {activeCropsForPlot(plot.id)}
                      </p>
                      <div className="row-gap" style={{ marginTop: "0.75rem", gap: "0.45rem" }}>
                        <Link
                          to={`/farmer/crops?plotId=${plot.id}`}
                          className="ui-btn ui-btn-secondary"
                        >
                          <CropIcon width={16} height={16} />
                          <span>Crops</span>
                        </Link>
                        <Link
                          to="/farmer/soil"
                          className="ui-btn ui-btn-secondary"
                        >
                          <SoilIcon width={16} height={16} />
                          <span>Soil</span>
                        </Link>
                        <Link
                          to="/farmer/weather"
                          className="ui-btn ui-btn-secondary"
                        >
                          <WeatherIcon width={16} height={16} />
                          <span>Weather</span>
                        </Link>
                        <Link
                          to={`/farmer/recommendations?mode=CROP&plotId=${plot.id}`}
                          className="ui-btn ui-btn-primary"
                        >
                          <AiSparkIcon width={16} height={16} />
                          <span>Smart AI</span>
                        </Link>
                      </div>
                    </div>
                  ))}
                </div>

                <DataTable
                  caption="Detailed farm plot directory"
                  columns={columns}
                  rows={plots}
                  rowKey={(p) => p.id}
                />
              </div>
            )}
          </Card>
        </div>
      )}
    </WorkspaceLayout>
  );
}

import { useCallback, useEffect, useState, type FormEvent } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { ApiClientError } from "../api/client";
import { cropApi } from "../api/cropApi";
import { farmerApi } from "../api/farmerApi";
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
import type {
  CropStatus,
  CropSummary,
  MasterCropOption,
  PagedResponse,
} from "../types/crop";
import type { AreaUnit, FarmPlot } from "../types/farmer";

const CROP_STATUSES: { value: CropStatus; label: string }[] = [
  { value: "PLANNED", label: "Planned" },
  { value: "ACTIVE", label: "Active" },
  { value: "HARVESTED", label: "Harvested" },
  { value: "FAILED", label: "Failed" },
  { value: "CANCELLED", label: "Cancelled" },
];

const AREA_UNITS: { value: AreaUnit; label: string }[] = [
  { value: "ACRE", label: "Acre" },
  { value: "HECTARE", label: "Hectare" },
  { value: "SQ_METER", label: "Sq. Meter" },
];

export function FarmerCropsPage() {
  const { showToast } = useToast();
  const [searchParams] = useSearchParams();
  const [plots, setPlots] = useState<FarmPlot[]>([]);
  const [masterCrops, setMasterCrops] = useState<MasterCropOption[]>([]);
  const [cropsPage, setCropsPage] = useState<PagedResponse<CropSummary> | null>(
    null
  );

  // Filters
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState<CropStatus | "">("");
  const [plotFilter, setPlotFilter] = useState<number | "">("");
  const [page, setPage] = useState(0);

  // Loading & errors
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Form state
  const [editingId, setEditingId] = useState<number | null>(null);
  const [plotId, setPlotId] = useState<string>("");
  const [masterCropId, setMasterCropId] = useState<string>("");
  const [cropName, setCropName] = useState("");
  const [variety, setVariety] = useState("");
  const [plantedAreaValue, setPlantedAreaValue] = useState("");
  const [plantedAreaUnit, setPlantedAreaUnit] = useState<AreaUnit>("ACRE");
  const [plantingDate, setPlantingDate] = useState("");
  const [expectedHarvestDate, setExpectedHarvestDate] = useState("");
  const [actualHarvestDate, setActualHarvestDate] = useState("");
  const [status, setStatus] = useState<CropStatus>("ACTIVE");
  const [growthStage, setGrowthStage] = useState("");
  const [notes, setNotes] = useState("");
  const [saving, setSaving] = useState(false);

  const loadMetadata = useCallback(async () => {
    const [plotList, masterList] = await Promise.all([
      farmerApi.listPlots(),
      cropApi.listMasterCrops(),
    ]);
    setPlots(plotList);
    setMasterCrops(masterList);
    if (plotList.length > 0 && !plotId) {
      setPlotId(String(plotList[0].id));
    }
  }, [plotId]);

  const loadCrops = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await cropApi.listCrops({
        search,
        status: statusFilter,
        plotId: plotFilter,
        page,
        size: 8,
      });
      setCropsPage(data);
    } catch (err) {
      setError(
        err instanceof ApiClientError ? err.message : "Failed to load crops."
      );
    } finally {
      setLoading(false);
    }
  }, [search, statusFilter, plotFilter, page]);

  useEffect(() => {
    void loadMetadata().catch(() => {
      // Handled via crops load / empty plots UI
    });
  }, [loadMetadata]);

  useEffect(() => {
    const queryPlotId = searchParams.get("plotId");
    const queryCrop = searchParams.get("crop");
    if (queryPlotId && /^\d+$/.test(queryPlotId)) {
      setPlotFilter(Number(queryPlotId));
      setPlotId(queryPlotId);
    }
    if (queryCrop && !editingId) {
      setCropName(queryCrop);
    }
  }, [searchParams, editingId]);

  useEffect(() => {
    void loadCrops();
  }, [loadCrops]);

  const resetForm = () => {
    setEditingId(null);
    setMasterCropId("");
    setCropName("");
    setVariety("");
    setPlantedAreaValue("");
    setPlantedAreaUnit("ACRE");
    setPlantingDate("");
    setExpectedHarvestDate("");
    setActualHarvestDate("");
    setStatus("ACTIVE");
    setGrowthStage("");
    setNotes("");
    if (plots.length > 0) setPlotId(String(plots[0].id));
  };

  const handleMasterCropChange = (selectedId: string) => {
    setMasterCropId(selectedId);
    const match = masterCrops.find((m) => String(m.id) === selectedId);
    if (match) {
      setCropName(match.cropName);
      if (plantingDate && match.typicalDurationDays) {
        const dt = new Date(plantingDate);
        dt.setDate(dt.getDate() + match.typicalDurationDays);
        setExpectedHarvestDate(dt.toISOString().slice(0, 10));
      }
    }
  };

  const startEdit = async (cropId: number) => {
    try {
      const detail = await cropApi.getCropDetail(cropId);
      setEditingId(detail.id);
      setPlotId(String(detail.plotId));
      setMasterCropId(detail.masterCropId ? String(detail.masterCropId) : "");
      setCropName(detail.cropName);
      setVariety(detail.variety ?? "");
      setPlantedAreaValue(String(detail.plantedAreaValue));
      setPlantedAreaUnit(detail.plantedAreaUnit);
      setPlantingDate(detail.plantingDate);
      setExpectedHarvestDate(detail.expectedHarvestDate ?? "");
      setActualHarvestDate(detail.actualHarvestDate ?? "");
      setStatus(detail.status);
      setGrowthStage(detail.growthStage ?? "");
      setNotes(detail.notes ?? "");
    } catch (err) {
      showToast({
        variant: "error",
        title: "Load failed",
        message:
          err instanceof ApiClientError ? err.message : "Could not load crop.",
      });
    }
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!plotId) {
      showToast({
        variant: "warning",
        title: "Plot required",
        message: "Please create a farm plot in My Profile first.",
      });
      return;
    }

    setSaving(true);
    try {
      const payload = {
        plotId: Number(plotId),
        masterCropId: masterCropId ? Number(masterCropId) : null,
        cropName,
        variety: variety || null,
        plantedAreaValue: Number(plantedAreaValue),
        plantedAreaUnit,
        plantingDate,
        expectedHarvestDate: expectedHarvestDate || null,
        actualHarvestDate: actualHarvestDate || null,
        status,
        growthStage: growthStage || null,
        notes: notes || null,
      };
      if (editingId !== null) {
        await cropApi.updateCrop(editingId, payload);
        showToast({ variant: "success", title: "Crop updated" });
      } else {
        await cropApi.createCrop(payload);
        showToast({ variant: "success", title: "Crop added" });
      }
      resetForm();
      await loadCrops();
    } catch (err) {
      showToast({
        variant: "error",
        title: "Save failed",
        message:
          err instanceof ApiClientError ? err.message : "Could not save crop.",
      });
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (cropId: number) => {
    try {
      await cropApi.deleteCrop(cropId);
      if (editingId === cropId) resetForm();
      showToast({ variant: "success", title: "Crop deleted" });
      await loadCrops();
    } catch (err) {
      showToast({
        variant: "error",
        title: "Delete failed",
        message:
          err instanceof ApiClientError ? err.message : "Could not delete crop.",
      });
    }
  };

  const columns: DataColumn<CropSummary>[] = [
    {
      key: "crop",
      header: "Crop & Variety",
      render: (c) => (
        <div>
          <Link to={`/farmer/crops/${c.id}`}>
            <strong>{c.cropName}</strong>
          </Link>
          {c.variety && <div className="muted">{c.variety}</div>}
        </div>
      ),
    },
    { key: "plot", header: "Plot", render: (c) => c.plotName },
    {
      key: "area",
      header: "Area",
      render: (c) => `${c.plantedAreaValue} ${c.plantedAreaUnit}`,
    },
    { key: "plantingDate", header: "Planted", render: (c) => c.plantingDate },
    {
      key: "status",
      header: "Status",
      render: (c) => (
        <StatusBadge
          tone={
            c.status === "ACTIVE"
              ? "success"
              : c.status === "FAILED"
                ? "error"
                : "neutral"
          }
        >
          {c.status}
        </StatusBadge>
      ),
    },
    {
      key: "actions",
      header: "Actions",
      render: (c) => (
        <div className="row-gap">
          <Link
            to={`/farmer/crops/${c.id}`}
            className="ui-btn ui-btn-secondary"
          >
            Timeline
          </Link>
          <Button variant="ghost" onClick={() => void startEdit(c.id)}>
            Edit
          </Button>
          <Button variant="danger" onClick={() => void handleDelete(c.id)}>
            Delete
          </Button>
        </div>
      ),
    },
  ];

  return (
    <WorkspaceLayout title="Crop Lifecycle Management">
      <div className="form-stack">
        <Card
          title={editingId !== null ? "Edit Crop Record" : "Add New Crop"}
          subtitle="Register planted crops with plot allocation, dates, and lifecycle status."
        >
          {plots.length === 0 ? (
            <EmptyState
              title="No Farm Plots Found"
              description="Add at least one farm plot in My Profile before registering crops."
              action={
                <Link to="/farmer/profile" className="ui-btn ui-btn-primary">
                  Add Farm Plot
                </Link>
              }
            />
          ) : (
            <form onSubmit={handleSubmit} className="form-stack">
              <div className="form-grid">
                <SelectInput
                  label="Farm Plot"
                  required
                  value={plotId}
                  options={plots.map((p) => ({
                    value: String(p.id),
                    label: `${p.plotName} (${p.areaValue} ${p.areaUnit})`,
                  }))}
                  onChange={(e) => setPlotId(e.target.value)}
                />

                <SelectInput
                  label="Catalog Quick-Fill (Optional)"
                  value={masterCropId}
                  options={[
                    { value: "", label: "-- Custom Crop --" },
                    ...masterCrops.map((m) => ({
                      value: String(m.id),
                      label: `${m.cropName}${m.typicalSeason ? ` (${m.typicalSeason})` : ""}`,
                    })),
                  ]}
                  onChange={(e) => handleMasterCropChange(e.target.value)}
                />
              </div>

              <div className="form-grid">
                <TextInput
                  label="Crop Name"
                  required
                  value={cropName}
                  onChange={(e) => setCropName(e.target.value)}
                  placeholder="e.g., Wheat, Tomato"
                />
                <TextInput
                  label="Variety"
                  value={variety}
                  onChange={(e) => setVariety(e.target.value)}
                  placeholder="e.g., HD-2967"
                />
                <SelectInput
                  label="Status"
                  required
                  value={status}
                  options={CROP_STATUSES}
                  onChange={(e) => setStatus(e.target.value as CropStatus)}
                />
              </div>

              <div className="form-grid">
                <TextInput
                  label="Planted Area"
                  type="number"
                  step="0.01"
                  min="0.01"
                  required
                  value={plantedAreaValue}
                  onChange={(e) => setPlantedAreaValue(e.target.value)}
                />
                <SelectInput
                  label="Area Unit"
                  value={plantedAreaUnit}
                  options={AREA_UNITS}
                  onChange={(e) =>
                    setPlantedAreaUnit(e.target.value as AreaUnit)
                  }
                />
                <TextInput
                  label="Growth Stage"
                  value={growthStage}
                  onChange={(e) => setGrowthStage(e.target.value)}
                  placeholder="e.g., VEGETATIVE, FLOWERING"
                />
              </div>

              <div className="form-grid">
                <TextInput
                  label="Planting Date"
                  type="date"
                  required
                  value={plantingDate}
                  onChange={(e) => setPlantingDate(e.target.value)}
                />
                <TextInput
                  label="Expected Harvest Date"
                  type="date"
                  value={expectedHarvestDate}
                  onChange={(e) => setExpectedHarvestDate(e.target.value)}
                />
                <TextInput
                  label="Actual Harvest Date"
                  type="date"
                  value={actualHarvestDate}
                  onChange={(e) => setActualHarvestDate(e.target.value)}
                />
              </div>

              <TextArea
                label="Notes"
                rows={2}
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
              />

              <div className="row-gap">
                <Button type="submit" loading={saving}>
                  {editingId !== null ? "Update Crop" : "Add Crop"}
                </Button>
                {editingId !== null && (
                  <Button variant="ghost" onClick={resetForm}>
                    Cancel Edit
                  </Button>
                )}
              </div>
            </form>
          )}
        </Card>

        <Card
          title="My Crops"
          subtitle="Search, filter by plot or status, and open a crop for fertilizer and irrigation tracking."
        >
          <div className="form-stack">
            <div className="form-grid">
              <TextInput
                label="Search Crop or Variety"
                value={search}
                onChange={(e) => {
                  setSearch(e.target.value);
                  setPage(0);
                }}
                placeholder="Search by name or variety..."
              />
              <SelectInput
                label="Filter by Status"
                value={statusFilter}
                options={[
                  { value: "", label: "All Statuses" },
                  ...CROP_STATUSES,
                ]}
                onChange={(e) => {
                  setStatusFilter(e.target.value as CropStatus | "");
                  setPage(0);
                }}
              />
              <SelectInput
                label="Filter by Plot"
                value={plotFilter === "" ? "" : String(plotFilter)}
                options={[
                  { value: "", label: "All Plots" },
                  ...plots.map((p) => ({
                    value: String(p.id),
                    label: p.plotName,
                  })),
                ]}
                onChange={(e) => {
                  setPlotFilter(e.target.value ? Number(e.target.value) : "");
                  setPage(0);
                }}
              />
            </div>

            {loading ? (
              <LoadingState message="Loading crops..." />
            ) : error ? (
              <ErrorState message={error} onRetry={() => void loadCrops()} />
            ) : (
              <>
                <DataTable
                  caption="Farmer crop records"
                  columns={columns}
                  rows={cropsPage?.items ?? []}
                  rowKey={(c) => c.id}
                  emptyTitle="No Matching Crops"
                  emptyDescription="Try clearing your filters or add a new crop above."
                />

                {cropsPage && cropsPage.totalPages > 1 && (
                  <div className="row-gap" style={{ justifyContent: "space-between" }}>
                    <span className="muted">
                      Page {cropsPage.page + 1} of {cropsPage.totalPages} (
                      {cropsPage.totalElements} total)
                    </span>
                    <div className="row-gap">
                      <Button
                        variant="secondary"
                        disabled={cropsPage.page === 0}
                        onClick={() => setPage((p) => Math.max(0, p - 1))}
                      >
                        Previous
                      </Button>
                      <Button
                        variant="secondary"
                        disabled={cropsPage.page + 1 >= cropsPage.totalPages}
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

import { useCallback, useEffect, useState, type FormEvent } from "react";
import { Link } from "react-router-dom";
import { ApiClientError } from "../api/client";
import { cropApi } from "../api/cropApi";
import { weatherApi } from "../api/weatherApi";
import {
  Button,
  Card,
  DataTable,
  EmptyState,
  ErrorState,
  LoadingState,
  SelectInput,
  StatusBadge,
  TextInput,
  type DataColumn,
} from "../components/ui";
import { useToast } from "../context/ToastContext";
import { WorkspaceLayout } from "../layouts/WorkspaceLayout";
import type {
  CropSummary,
  FarmerIrrigationSchedule,
  IrrigationStatus,
} from "../types/crop";
import type { WeatherOverviewResponse } from "../types/weather";

const IRRIGATION_METHODS = [
  { value: "Drip", label: "Drip Micro-Irrigation" },
  { value: "Sprinkler", label: "Sprinkler" },
  { value: "Furrow", label: "Furrow Irrigation" },
  { value: "Basin / Flood", label: "Basin / Surface Flood" },
  { value: "Manual", label: "Manual Watering" },
];

export function FarmerIrrigationPage() {
  const { showToast } = useToast();
  const [schedules, setSchedules] = useState<FarmerIrrigationSchedule[]>([]);
  const [crops, setCrops] = useState<CropSummary[]>([]);
  const [weather, setWeather] = useState<WeatherOverviewResponse | null>(null);
  const [statusFilter, setStatusFilter] = useState<IrrigationStatus | "">("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Create form state
  const [cropId, setCropId] = useState("");
  const [scheduledDate, setScheduledDate] = useState(() =>
    new Date().toISOString().slice(0, 10)
  );
  const [scheduledTime, setScheduledTime] = useState("06:30");
  const [waterAmountLiters, setWaterAmountLiters] = useState("800");
  const [irrigationMethod, setIrrigationMethod] = useState("Drip");
  const [notes, setNotes] = useState("");
  const [saving, setSaving] = useState(false);

  const loadData = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [irrigList, cropPage, weatherRes] = await Promise.all([
        cropApi.listAllIrrigations(),
        cropApi.listCrops({ page: 0, size: 100 }),
        weatherApi.getOverview(null, false).catch(() => null),
      ]);
      setSchedules(irrigList);
      setCrops(cropPage.items);
      setWeather(weatherRes);
      if (cropPage.items.length > 0 && !cropId) {
        setCropId(String(cropPage.items[0].id));
      }
    } catch (err) {
      setError(
        err instanceof ApiClientError
          ? err.message
          : "Failed to load irrigation schedules."
      );
    } finally {
      setLoading(false);
    }
  }, [cropId]);

  useEffect(() => {
    void loadData();
  }, [loadData]);

  const handleScheduleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!cropId) {
      showToast({
        variant: "warning",
        title: "Crop required",
        message: "Please create a crop first in Crop Management.",
      });
      return;
    }
    setSaving(true);
    try {
      await cropApi.addIrrigationSchedule(Number(cropId), {
        scheduledDate,
        scheduledTime: scheduledTime || null,
        waterAmountLiters: waterAmountLiters ? Number(waterAmountLiters) : null,
        irrigationMethod: irrigationMethod || null,
        notes: notes.trim() || null,
      });
      setNotes("");
      showToast({
        variant: "success",
        title: "Irrigation scheduled",
        message: "Saved to database and added to crop timeline.",
      });
      await loadData();
    } catch (err) {
      showToast({
        variant: "error",
        title: "Save failed",
        message:
          err instanceof ApiClientError
            ? err.message
            : "Could not create irrigation schedule.",
      });
    } finally {
      setSaving(false);
    }
  };

  const handleStatusChange = async (
    item: FarmerIrrigationSchedule,
    nextStatus: IrrigationStatus
  ) => {
    try {
      await cropApi.updateIrrigationStatus(item.cropId, item.id, nextStatus);
      showToast({
        variant: "success",
        title: `Marked ${nextStatus.toLowerCase()}`,
      });
      await loadData();
    } catch (err) {
      showToast({
        variant: "error",
        title: "Update failed",
        message:
          err instanceof ApiClientError ? err.message : "Could not update status.",
      });
    }
  };

  const handleDelete = async (item: FarmerIrrigationSchedule) => {
    try {
      await cropApi.deleteIrrigationSchedule(item.cropId, item.id);
      showToast({ variant: "success", title: "Schedule deleted" });
      await loadData();
    } catch (err) {
      showToast({
        variant: "error",
        title: "Delete failed",
        message:
          err instanceof ApiClientError ? err.message : "Could not delete schedule.",
      });
    }
  };

  const filtered = statusFilter
    ? schedules.filter((s) => s.status === statusFilter)
    : schedules;

  const scheduledCount = schedules.filter((s) => s.status === "SCHEDULED").length;
  const completedCount = schedules.filter((s) => s.status === "COMPLETED").length;
  const plannedLiters = schedules
    .filter((s) => s.status === "SCHEDULED")
    .reduce((sum, s) => sum + (s.waterAmountLiters ?? 0), 0);
  const nextRainMm = weather?.forecast?.[0]?.rainfallMm;

  const columns: DataColumn<FarmerIrrigationSchedule>[] = [
    {
      key: "date",
      header: "Date & Time",
      render: (s) => (
        <div>
          <strong>{s.scheduledDate}</strong>
          {s.scheduledTime && (
            <div className="muted" style={{ fontSize: "0.82rem" }}>
              {s.scheduledTime}
            </div>
          )}
        </div>
      ),
    },
    {
      key: "crop",
      header: "Crop & Plot",
      render: (s) => (
        <div>
          <Link to={`/farmer/crops/${s.cropId}`}>
            <strong>{s.cropName}</strong>
          </Link>
          <div className="muted" style={{ fontSize: "0.82rem" }}>
            {s.plotName}
          </div>
        </div>
      ),
    },
    {
      key: "volume",
      header: "Water Volume",
      render: (s) =>
        s.waterAmountLiters != null ? `${s.waterAmountLiters} L` : "—",
    },
    {
      key: "method",
      header: "Method",
      render: (s) => s.irrigationMethod ?? "—",
    },
    {
      key: "status",
      header: "Status",
      render: (s) => (
        <StatusBadge
          tone={
            s.status === "COMPLETED"
              ? "success"
              : s.status === "SCHEDULED"
                ? "primary"
                : "warning"
          }
        >
          {s.status}
        </StatusBadge>
      ),
    },
    {
      key: "actions",
      header: "Actions",
      render: (s) => (
        <div className="row-gap" style={{ gap: "0.45rem" }}>
          {s.status === "SCHEDULED" && (
            <>
              <Button
                variant="primary"
                onClick={() => void handleStatusChange(s, "COMPLETED")}
              >
                Mark Done
              </Button>
              <Button
                variant="secondary"
                onClick={() => void handleStatusChange(s, "SKIPPED")}
              >
                Skip
              </Button>
            </>
          )}
          <Button variant="danger" onClick={() => void handleDelete(s)}>
            Delete
          </Button>
        </div>
      ),
    },
  ];

  return (
    <WorkspaceLayout title="Irrigation Management">
      {loading ? (
        <LoadingState message="Loading irrigation schedules across your crops..." />
      ) : error ? (
        <ErrorState message={error} onRetry={() => void loadData()} />
      ) : (
        <div className="form-stack" style={{ gap: "1.25rem" }}>
          <div className="grid-cards">
            <Card title="Upcoming Irrigations" subtitle="Pending field watering jobs">
              <div className="kpi-value-lg">{scheduledCount}</div>
              <div className="muted" style={{ marginTop: "0.35rem" }}>
                Planned volume: {plannedLiters.toLocaleString()} L
              </div>
            </Card>
            <Card title="Completed Sessions" subtitle="Logged irrigation runs">
              <div className="kpi-value-lg">{completedCount}</div>
              <div className="muted" style={{ marginTop: "0.35rem" }}>
                Total records: {schedules.length}
              </div>
            </Card>
            <Card title="Rain Advisory Signal" subtitle="Upcoming forecast rainfall">
              <div className="kpi-value-lg">
                {nextRainMm != null ? `${nextRainMm} mm` : "N/A"}
              </div>
              <div className="muted" style={{ marginTop: "0.35rem" }}>
                <Link to="/farmer/recommendations?mode=IRRIGATION">
                  Check AI Irrigation Advice →
                </Link>
              </div>
            </Card>
          </div>

          <Card
            title="Schedule New Irrigation"
            subtitle="Plan irrigation dates, water volume, and method for any active crop."
            action={
              <Link
                to="/farmer/recommendations?mode=IRRIGATION"
                className="ui-btn ui-btn-gold"
              >
                Open AI Irrigation Advisor
              </Link>
            }
          >
            {crops.length === 0 ? (
              <EmptyState
                title="No Crops Registered Yet"
                description="Register a crop in Crop Management before scheduling crop irrigation."
                action={
                  <Link to="/farmer/crops" className="ui-btn ui-btn-primary">
                    Go to Crop Management
                  </Link>
                }
              />
            ) : (
              <form onSubmit={handleScheduleSubmit} className="form-stack">
                <div className="form-grid">
                  <SelectInput
                    label="Select Crop"
                    required
                    value={cropId}
                    options={crops.map((c) => ({
                      value: String(c.id),
                      label: `${c.cropName} — ${c.plotName} (${c.status})`,
                    }))}
                    onChange={(e) => setCropId(e.target.value)}
                  />
                  <TextInput
                    label="Scheduled Date"
                    type="date"
                    required
                    value={scheduledDate}
                    onChange={(e) => setScheduledDate(e.target.value)}
                  />
                  <TextInput
                    label="Preferred Time"
                    type="time"
                    value={scheduledTime}
                    onChange={(e) => setScheduledTime(e.target.value)}
                  />
                </div>

                <div className="form-grid">
                  <TextInput
                    label="Water Volume (Liters)"
                    type="number"
                    step="1"
                    min="1"
                    value={waterAmountLiters}
                    onChange={(e) => setWaterAmountLiters(e.target.value)}
                  />
                  <SelectInput
                    label="Irrigation Method"
                    value={irrigationMethod}
                    options={IRRIGATION_METHODS}
                    onChange={(e) => setIrrigationMethod(e.target.value)}
                  />
                  <TextInput
                    label="Notes (Optional)"
                    value={notes}
                    onChange={(e) => setNotes(e.target.value)}
                    placeholder="e.g., Early morning cycle before heat"
                  />
                </div>

                <div>
                  <Button type="submit" loading={saving}>
                    Save Irrigation Schedule
                  </Button>
                </div>
              </form>
            )}
          </Card>

          <Card
            title="All Irrigation Schedules"
            subtitle="Track, complete, or skip schedules across all farm plots."
            action={
              <SelectInput
                label="Filter Status"
                value={statusFilter}
                options={[
                  { value: "", label: "All Statuses" },
                  { value: "SCHEDULED", label: "Scheduled" },
                  { value: "COMPLETED", label: "Completed" },
                  { value: "SKIPPED", label: "Skipped" },
                  { value: "CANCELLED", label: "Cancelled" },
                ]}
                onChange={(e) =>
                  setStatusFilter(e.target.value as IrrigationStatus | "")
                }
              />
            }
          >
            <DataTable
              caption="Farmer irrigation schedules"
              columns={columns}
              rows={filtered}
              rowKey={(s) => s.id}
              emptyTitle="No Irrigation Schedules Found"
              emptyDescription="Use the form above to schedule your first watering session."
            />
          </Card>
        </div>
      )}
    </WorkspaceLayout>
  );
}

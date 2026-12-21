import { useCallback, useEffect, useState, type FormEvent } from "react";
import { Link, useParams } from "react-router-dom";
import { ApiClientError } from "../api/client";
import { cropApi } from "../api/cropApi";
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
import type {
  CropDetail,
  FertilizerLog,
  IrrigationSchedule,
  IrrigationStatus,
  TimelineEvent,
} from "../types/crop";

export function CropDetailPage() {
  const { cropId } = useParams();
  const numericId = Number(cropId);
  const { showToast } = useToast();

  const [detail, setDetail] = useState<CropDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Fertilizer form
  const [fertilizerName, setFertilizerName] = useState("");
  const [npkRatio, setNpkRatio] = useState("");
  const [quantityValue, setQuantityValue] = useState("");
  const [quantityUnit, setQuantityUnit] = useState("KG");
  const [applicationMethod, setApplicationMethod] = useState("");
  const [appliedAt, setAppliedAt] = useState("");
  const [savingFert, setSavingFert] = useState(false);

  // Irrigation form
  const [scheduledDate, setScheduledDate] = useState("");
  const [scheduledTime, setScheduledTime] = useState("");
  const [waterAmountLiters, setWaterAmountLiters] = useState("");
  const [irrigationMethod, setIrrigationMethod] = useState("");
  const [savingIrrig, setSavingIrrig] = useState(false);

  const loadDetail = useCallback(async () => {
    if (!Number.isFinite(numericId)) {
      setError("Invalid crop ID.");
      setLoading(false);
      return;
    }
    setLoading(true);
    setError(null);
    try {
      setDetail(await cropApi.getCropDetail(numericId));
    } catch (err) {
      setError(
        err instanceof ApiClientError
          ? err.message
          : "Unable to load crop details."
      );
    } finally {
      setLoading(false);
    }
  }, [numericId]);

  useEffect(() => {
    void loadDetail();
  }, [loadDetail]);

  const handleAddFertilizer = async (e: FormEvent) => {
    e.preventDefault();
    setSavingFert(true);
    try {
      await cropApi.addFertilizerLog(numericId, {
        fertilizerName,
        npkRatio: npkRatio || null,
        quantityValue: Number(quantityValue),
        quantityUnit,
        applicationMethod: applicationMethod || null,
        appliedAt,
      });
      setFertilizerName("");
      setNpkRatio("");
      setQuantityValue("");
      setApplicationMethod("");
      setAppliedAt("");
      showToast({ variant: "success", title: "Fertilizer log added" });
      await loadDetail();
    } catch (err) {
      showToast({
        variant: "error",
        title: "Failed to log fertilizer",
        message: err instanceof ApiClientError ? err.message : "Save failed.",
      });
    } finally {
      setSavingFert(false);
    }
  };

  const handleDeleteFertilizer = async (logId: number) => {
    try {
      await cropApi.deleteFertilizerLog(numericId, logId);
      showToast({ variant: "success", title: "Fertilizer log removed" });
      await loadDetail();
    } catch (err) {
      showToast({
        variant: "error",
        title: "Delete failed",
        message: err instanceof ApiClientError ? err.message : "Delete failed.",
      });
    }
  };

  const handleAddIrrigation = async (e: FormEvent) => {
    e.preventDefault();
    setSavingIrrig(true);
    try {
      await cropApi.addIrrigationSchedule(numericId, {
        scheduledDate,
        scheduledTime: scheduledTime || null,
        waterAmountLiters: waterAmountLiters
          ? Number(waterAmountLiters)
          : null,
        irrigationMethod: irrigationMethod || null,
      });
      setScheduledDate("");
      setScheduledTime("");
      setWaterAmountLiters("");
      setIrrigationMethod("");
      showToast({ variant: "success", title: "Irrigation scheduled" });
      await loadDetail();
    } catch (err) {
      showToast({
        variant: "error",
        title: "Failed to schedule irrigation",
        message: err instanceof ApiClientError ? err.message : "Save failed.",
      });
    } finally {
      setSavingIrrig(false);
    }
  };

  const handleIrrigationStatus = async (
    scheduleId: number,
    nextStatus: IrrigationStatus
  ) => {
    try {
      await cropApi.updateIrrigationStatus(numericId, scheduleId, nextStatus);
      showToast({ variant: "success", title: `Marked ${nextStatus}` });
      await loadDetail();
    } catch (err) {
      showToast({
        variant: "error",
        title: "Update failed",
        message: err instanceof ApiClientError ? err.message : "Update failed.",
      });
    }
  };

  const handleDeleteIrrigation = async (scheduleId: number) => {
    try {
      await cropApi.deleteIrrigationSchedule(numericId, scheduleId);
      showToast({ variant: "success", title: "Schedule deleted" });
      await loadDetail();
    } catch (err) {
      showToast({
        variant: "error",
        title: "Delete failed",
        message: err instanceof ApiClientError ? err.message : "Delete failed.",
      });
    }
  };

  const timelineCols: DataColumn<TimelineEvent>[] = [
    { key: "date", header: "Date", render: (t) => t.eventDate },
    {
      key: "type",
      header: "Milestone",
      render: (t) => <StatusBadge tone="primary">{t.eventType}</StatusBadge>,
    },
    { key: "title", header: "Event", render: (t) => <strong>{t.title}</strong> },
    { key: "detail", header: "Details", render: (t) => t.detail },
  ];

  const fertCols: DataColumn<FertilizerLog>[] = [
    { key: "date", header: "Applied", render: (f) => f.appliedAt },
    { key: "name", header: "Fertilizer", render: (f) => f.fertilizerName },
    { key: "npk", header: "NPK", render: (f) => f.npkRatio ?? "—" },
    {
      key: "qty",
      header: "Quantity",
      render: (f) => `${f.quantityValue} ${f.quantityUnit}`,
    },
    { key: "method", header: "Method", render: (f) => f.applicationMethod ?? "—" },
    {
      key: "actions",
      header: "Actions",
      render: (f) => (
        <Button
          variant="danger"
          onClick={() => void handleDeleteFertilizer(f.id)}
        >
          Remove
        </Button>
      ),
    },
  ];

  const irrigCols: DataColumn<IrrigationSchedule>[] = [
    {
      key: "date",
      header: "Scheduled",
      render: (ir) =>
        `${ir.scheduledDate}${ir.scheduledTime ? ` ${ir.scheduledTime.slice(0, 5)}` : ""}`,
    },
    {
      key: "water",
      header: "Water (L)",
      render: (ir) =>
        ir.waterAmountLiters != null ? `${ir.waterAmountLiters} L` : "—",
    },
    { key: "method", header: "Method", render: (ir) => ir.irrigationMethod ?? "—" },
    {
      key: "status",
      header: "Status",
      render: (ir) => (
        <StatusBadge
          tone={ir.status === "COMPLETED" ? "success" : "neutral"}
        >
          {ir.status}
        </StatusBadge>
      ),
    },
    {
      key: "actions",
      header: "Actions",
      render: (ir) => (
        <div className="row-gap">
          {ir.status === "SCHEDULED" && (
            <>
              <Button
                variant="secondary"
                onClick={() => void handleIrrigationStatus(ir.id, "COMPLETED")}
              >
                Complete
              </Button>
              <Button
                variant="ghost"
                onClick={() => void handleIrrigationStatus(ir.id, "SKIPPED")}
              >
                Skip
              </Button>
            </>
          )}
          <Button
            variant="danger"
            onClick={() => void handleDeleteIrrigation(ir.id)}
          >
            Remove
          </Button>
        </div>
      ),
    },
  ];

  return (
    <WorkspaceLayout title={detail ? detail.cropName : "Crop Timeline"}>
      {loading ? (
        <LoadingState message="Loading crop lifecycle timeline..." />
      ) : error || !detail ? (
        <ErrorState
          message={error ?? "Crop not found."}
          onRetry={() => void loadDetail()}
        />
      ) : (
        <div className="form-stack">
          <Card
            title={`${detail.cropName}${detail.variety ? ` (${detail.variety})` : ""}`}
            subtitle={`Plot: ${detail.plotName} • Area: ${detail.plantedAreaValue} ${detail.plantedAreaUnit}`}
            action={
              <div className="row-gap">
                <StatusBadge tone="primary">{detail.status}</StatusBadge>
                <Link
                  to={`/farmer/monitoring?cropId=${detail.id}`}
                  className="ui-btn ui-btn-secondary"
                >
                  Field Monitoring
                </Link>
                <Link to="/farmer/crops" className="ui-btn ui-btn-ghost">
                  Back to Crops
                </Link>
              </div>
            }
          >
            <div className="grid-cards">
              <div>
                <strong>Planting Date:</strong> {detail.plantingDate}
              </div>
              <div>
                <strong>Expected Harvest:</strong>{" "}
                {detail.expectedHarvestDate ?? "Not set"}
              </div>
              <div>
                <strong>Actual Harvest:</strong>{" "}
                {detail.actualHarvestDate ?? "Not harvested"}
              </div>
              <div>
                <strong>Growth Stage:</strong> {detail.growthStage ?? "—"}
              </div>
            </div>
            {detail.notes && (
              <p className="muted" style={{ marginBottom: 0, marginTop: "0.75rem" }}>
                Notes: {detail.notes}
              </p>
            )}
          </Card>

          <Card
            title="Cultivation Timeline"
            subtitle="Chronological lifecycle events from sowing to harvest"
          >
            <DataTable
              caption="Crop lifecycle timeline"
              columns={timelineCols}
              rows={detail.timeline}
              rowKey={(t) => `${t.eventDate}-${t.eventType}-${t.title}`}
            />
          </Card>

          <Card title="Fertilizer Application Logs">
            <div className="form-stack">
              <form onSubmit={handleAddFertilizer} className="form-stack">
                <div className="form-grid">
                  <TextInput
                    label="Fertilizer Name"
                    required
                    value={fertilizerName}
                    onChange={(e) => setFertilizerName(e.target.value)}
                    placeholder="e.g., Urea, DAP, Vermicompost"
                  />
                  <TextInput
                    label="NPK Ratio"
                    value={npkRatio}
                    onChange={(e) => setNpkRatio(e.target.value)}
                    placeholder="e.g., 46-0-0"
                  />
                  <TextInput
                    label="Quantity"
                    type="number"
                    step="0.01"
                    min="0.01"
                    required
                    value={quantityValue}
                    onChange={(e) => setQuantityValue(e.target.value)}
                  />
                  <SelectInput
                    label="Unit"
                    value={quantityUnit}
                    options={[
                      { value: "KG", label: "KG" },
                      { value: "LITER", label: "Liter" },
                      { value: "TON", label: "Ton" },
                    ]}
                    onChange={(e) => setQuantityUnit(e.target.value)}
                  />
                </div>

                <div className="form-grid">
                  <TextInput
                    label="Application Method"
                    value={applicationMethod}
                    onChange={(e) => setApplicationMethod(e.target.value)}
                    placeholder="e.g., Basal, Top dressing, Fertigation"
                  />
                  <TextInput
                    label="Applied Date"
                    type="date"
                    required
                    value={appliedAt}
                    onChange={(e) => setAppliedAt(e.target.value)}
                  />
                </div>

                <div>
                  <Button type="submit" loading={savingFert}>
                    Log Fertilizer
                  </Button>
                </div>
              </form>

              <DataTable
                caption="Fertilizer logs"
                columns={fertCols}
                rows={detail.fertilizerLogs}
                rowKey={(f) => f.id}
                emptyTitle="No Fertilizer Applications Yet"
                emptyDescription="Record fertilizer types, quantities, and dates above."
              />
            </div>
          </Card>

          <Card title="Irrigation Schedules">
            <div className="form-stack">
              <form onSubmit={handleAddIrrigation} className="form-stack">
                <div className="form-grid">
                  <TextInput
                    label="Scheduled Date"
                    type="date"
                    required
                    value={scheduledDate}
                    onChange={(e) => setScheduledDate(e.target.value)}
                  />
                  <TextInput
                    label="Time (Optional)"
                    type="time"
                    value={scheduledTime}
                    onChange={(e) => setScheduledTime(e.target.value)}
                  />
                  <TextInput
                    label="Water Amount (Liters)"
                    type="number"
                    step="1"
                    min="1"
                    value={waterAmountLiters}
                    onChange={(e) => setWaterAmountLiters(e.target.value)}
                  />
                  <TextInput
                    label="Method"
                    value={irrigationMethod}
                    onChange={(e) => setIrrigationMethod(e.target.value)}
                    placeholder="e.g., Drip, Sprinkler, Furrow"
                  />
                </div>

                <div>
                  <Button type="submit" loading={savingIrrig}>
                    Schedule Irrigation
                  </Button>
                </div>
              </form>

              <DataTable
                caption="Irrigation schedules"
                columns={irrigCols}
                rows={detail.irrigationSchedules}
                rowKey={(ir) => ir.id}
                emptyTitle="No Irrigation Schedules Yet"
                emptyDescription="Plan upcoming irrigation dates and track water usage above."
              />
            </div>
          </Card>
        </div>
      )}
    </WorkspaceLayout>
  );
}

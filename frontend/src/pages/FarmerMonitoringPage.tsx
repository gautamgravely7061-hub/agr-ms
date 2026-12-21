import { useCallback, useEffect, useState, type FormEvent } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { ApiClientError } from "../api/client";
import { cropApi } from "../api/cropApi";
import { monitoringApi } from "../api/monitoringApi";
import { AuthorizedImage } from "../components/AuthorizedImage";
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
import type { CropSummary } from "../types/crop";
import type {
  DiseasePestEntryType,
  DiseasePestReference,
  HealthStatus,
  MonitoringLog,
} from "../types/monitoring";

const HEALTH_OPTIONS: { value: HealthStatus; label: string }[] = [
  { value: "HEALTHY", label: "Healthy" },
  { value: "MODERATE_STRESS", label: "Moderate Stress" },
  { value: "SEVERE_STRESS", label: "Severe Stress" },
  { value: "DISEASED", label: "Diseased" },
  { value: "PEST_AFFECTED", label: "Pest Affected" },
];

export function FarmerMonitoringPage() {
  const { showToast } = useToast();
  const [searchParams] = useSearchParams();
  const initialCropParam = searchParams.get("cropId");

  const [crops, setCrops] = useState<CropSummary[]>([]);
  const [selectedCropId, setSelectedCropId] = useState<number | null>(null);
  const [logs, setLogs] = useState<MonitoringLog[]>([]);
  const [kbEntries, setKbEntries] = useState<DiseasePestReference[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Observation form
  const [growthStage, setGrowthStage] = useState("");
  const [healthStatus, setHealthStatus] = useState<HealthStatus>("HEALTHY");
  const [diseaseRefId, setDiseaseRefId] = useState("");
  const [diseaseObserved, setDiseaseObserved] = useState("");
  const [pestObserved, setPestObserved] = useState("");
  const [soilMoisturePct, setSoilMoisturePct] = useState("");
  const [actionTaken, setActionTaken] = useState("");
  const [observedAt, setObservedAt] = useState(() =>
    new Date().toISOString().slice(0, 16)
  );
  const [notes, setNotes] = useState("");
  const [savingLog, setSavingLog] = useState(false);

  // Image upload per log
  const [uploadFiles, setUploadFiles] = useState<Record<number, File | null>>({});
  const [uploadCaptions, setUploadCaptions] = useState<Record<number, string>>({});
  const [uploadingLogId, setUploadingLogId] = useState<number | null>(null);

  // Knowledge base filter
  const [kbType, setKbType] = useState<DiseasePestEntryType | "">("");
  const [kbSearch, setKbSearch] = useState("");

  const loadLogs = useCallback(async (cropId: number) => {
    setLoading(true);
    setError(null);
    try {
      setLogs(await monitoringApi.listLogs(cropId));
    } catch (err) {
      setError(
        err instanceof ApiClientError
          ? err.message
          : "Failed to load monitoring history."
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    Promise.all([
      cropApi.listCrops({ page: 0, size: 50 }),
      monitoringApi.searchDiseasesPests(),
    ])
      .then(([cropPage, refs]) => {
        setCrops(cropPage.items);
        setKbEntries(refs);
        if (cropPage.items.length > 0) {
          const requestedId = initialCropParam ? Number(initialCropParam) : NaN;
          const found = cropPage.items.find((c) => c.id === requestedId);
          const chosenId = found ? found.id : cropPage.items[0].id;
          setSelectedCropId(chosenId);
          void loadLogs(chosenId);
        } else {
          setLoading(false);
        }
      })
      .catch((err) => {
        setError(
          err instanceof ApiClientError
            ? err.message
            : "Failed to initialize monitoring workspace."
        );
        setLoading(false);
      });
  }, [initialCropParam, loadLogs]);

  const handleFilterKb = async (
    nextType: DiseasePestEntryType | "",
    nextSearch: string
  ) => {
    setKbType(nextType);
    setKbSearch(nextSearch);
    try {
      setKbEntries(await monitoringApi.searchDiseasesPests(nextType, nextSearch));
    } catch {
      // Keep current table if filter request fails transiently
    }
  };

  const handleAddLog = async (e: FormEvent) => {
    e.preventDefault();
    if (selectedCropId === null) return;
    setSavingLog(true);
    try {
      await monitoringApi.addLog(selectedCropId, {
        growthStage: growthStage || null,
        healthStatus,
        diseaseRefId: diseaseRefId ? Number(diseaseRefId) : null,
        diseaseObserved: diseaseObserved || null,
        pestObserved: pestObserved || null,
        soilMoisturePct: soilMoisturePct.trim()
          ? Number(soilMoisturePct)
          : null,
        actionTaken: actionTaken || null,
        observedAt: new Date(observedAt).toISOString(),
        notes: notes || null,
      });
      setGrowthStage("");
      setDiseaseRefId("");
      setDiseaseObserved("");
      setPestObserved("");
      setSoilMoisturePct("");
      setActionTaken("");
      setNotes("");
      showToast({ variant: "success", title: "Monitoring observation saved" });
      await loadLogs(selectedCropId);
    } catch (err) {
      showToast({
        variant: "error",
        title: "Save failed",
        message:
          err instanceof ApiClientError ? err.message : "Could not save log.",
      });
    } finally {
      setSavingLog(false);
    }
  };

  const handleDeleteLog = async (logId: number) => {
    if (selectedCropId === null) return;
    try {
      await monitoringApi.deleteLog(selectedCropId, logId);
      showToast({ variant: "success", title: "Monitoring log deleted" });
      await loadLogs(selectedCropId);
    } catch (err) {
      showToast({
        variant: "error",
        title: "Delete failed",
        message: err instanceof ApiClientError ? err.message : "Delete failed.",
      });
    }
  };

  const handleUploadImage = async (logId: number) => {
    const file = uploadFiles[logId];
    if (!file || selectedCropId === null) {
      showToast({
        variant: "warning",
        title: "Select an image",
        message: "Choose a JPG, PNG, or WEBP file (max 5 MB).",
      });
      return;
    }
    setUploadingLogId(logId);
    try {
      await monitoringApi.uploadImage(logId, file, uploadCaptions[logId]);
      setUploadFiles((prev) => ({ ...prev, [logId]: null }));
      setUploadCaptions((prev) => ({ ...prev, [logId]: "" }));
      showToast({ variant: "success", title: "Crop photo uploaded" });
      await loadLogs(selectedCropId);
    } catch (err) {
      showToast({
        variant: "error",
        title: "Upload rejected",
        message:
          err instanceof ApiClientError ? err.message : "Image upload failed.",
      });
    } finally {
      setUploadingLogId(null);
    }
  };

  const handleDeleteImage = async (imageId: number) => {
    if (selectedCropId === null) return;
    try {
      await monitoringApi.deleteImage(imageId);
      showToast({ variant: "success", title: "Photo removed" });
      await loadLogs(selectedCropId);
    } catch (err) {
      showToast({
        variant: "error",
        title: "Delete failed",
        message: err instanceof ApiClientError ? err.message : "Delete failed.",
      });
    }
  };

  const selectedRef = kbEntries.find((r) => String(r.id) === diseaseRefId);

  const kbColumns: DataColumn<DiseasePestReference>[] = [
    {
      key: "type",
      header: "Type",
      render: (r) => (
        <StatusBadge tone={r.entryType === "DISEASE" ? "warning" : "primary"}>
          {r.entryType}
        </StatusBadge>
      ),
    },
    {
      key: "name",
      header: "Name & Crops",
      render: (r) => (
        <div>
          <strong>{r.name}</strong>
          {r.affectedCrops && <div className="muted">{r.affectedCrops}</div>}
        </div>
      ),
    },
    { key: "symptoms", header: "Symptoms", render: (r) => r.symptoms ?? "—" },
    {
      key: "guidance",
      header: "Preventive & Corrective Guidance",
      render: (r) => (
        <div>
          {r.preventiveMeasures && <div>Prevent: {r.preventiveMeasures}</div>}
          {r.correctiveMeasures && (
            <div className="muted">Correct: {r.correctiveMeasures}</div>
          )}
        </div>
      ),
    },
  ];

  return (
    <WorkspaceLayout title="Crop Monitoring & Field Logs">
      <div className="form-stack">
        <div className="ui-alert ui-alert-info">
          <strong>Manual Observation &amp; Reference Knowledge Base:</strong>{" "}
          Record field inspections, pest/disease sightings, and dated crop
          photographs. Automated image-based disease diagnosis is not enabled;
          reference entries below are informational guidance only.
        </div>

        {crops.length === 0 && !loading ? (
          <Card title="Crop Monitoring">
            <EmptyState
              title="No Crops Registered Yet"
              description="Register a crop in Crop Lifecycle Management before recording field monitoring logs."
              action={
                <Link to="/farmer/crops" className="ui-btn ui-btn-primary">
                  Go to Crops
                </Link>
              }
            />
          </Card>
        ) : (
          <>
            <Card title="Select Crop">
              <SelectInput
                label="Crop"
                value={selectedCropId != null ? String(selectedCropId) : ""}
                options={crops.map((c) => ({
                  value: String(c.id),
                  label: `${c.cropName}${c.variety ? ` (${c.variety})` : ""} — ${c.plotName}`,
                }))}
                onChange={(e) => {
                  const id = Number(e.target.value);
                  setSelectedCropId(id);
                  void loadLogs(id);
                }}
              />
            </Card>

            <Card
              title="Record Monitoring Observation"
              subtitle="Log plant vigor, growth milestones, moisture, and any disease/pest sightings."
            >
              <form onSubmit={handleAddLog} className="form-stack">
                <div className="form-grid">
                  <SelectInput
                    label="Health Status"
                    required
                    value={healthStatus}
                    options={HEALTH_OPTIONS}
                    onChange={(e) =>
                      setHealthStatus(e.target.value as HealthStatus)
                    }
                  />
                  <TextInput
                    label="Growth Stage"
                    value={growthStage}
                    onChange={(e) => setGrowthStage(e.target.value)}
                    placeholder="e.g., VEGETATIVE, FLOWERING"
                  />
                  <TextInput
                    label="Root-Zone Soil Moisture (%)"
                    type="number"
                    step="0.01"
                    min="0"
                    max="100"
                    value={soilMoisturePct}
                    onChange={(e) => setSoilMoisturePct(e.target.value)}
                  />
                </div>

                <div className="form-grid">
                  <SelectInput
                    label="Reference Knowledge Base Entry (Optional)"
                    value={diseaseRefId}
                    options={[
                      { value: "", label: "-- None --" },
                      ...kbEntries.map((r) => ({
                        value: String(r.id),
                        label: `[${r.entryType}] ${r.name}`,
                      })),
                    ]}
                    onChange={(e) => setDiseaseRefId(e.target.value)}
                  />
                  <TextInput
                    label="Observation Date & Time"
                    type="datetime-local"
                    required
                    value={observedAt}
                    onChange={(e) => setObservedAt(e.target.value)}
                  />
                </div>

                {selectedRef && (
                  <div className="ui-alert ui-alert-info">
                    <strong>Reference ({selectedRef.name}):</strong>{" "}
                    {selectedRef.symptoms} — Preventive:{" "}
                    {selectedRef.preventiveMeasures}
                  </div>
                )}

                <div className="form-grid">
                  <TextInput
                    label="Disease Observed"
                    value={diseaseObserved}
                    onChange={(e) => setDiseaseObserved(e.target.value)}
                  />
                  <TextInput
                    label="Pest Observed"
                    value={pestObserved}
                    onChange={(e) => setPestObserved(e.target.value)}
                  />
                </div>

                <TextArea
                  label="Preventive / Corrective Action Taken"
                  rows={2}
                  value={actionTaken}
                  onChange={(e) => setActionTaken(e.target.value)}
                />

                <TextArea
                  label="Field Notes"
                  rows={2}
                  value={notes}
                  onChange={(e) => setNotes(e.target.value)}
                />

                <div>
                  <Button type="submit" loading={savingLog}>
                    Save Monitoring Log
                  </Button>
                </div>
              </form>
            </Card>

            <Card
              title="Chronological Monitoring History"
              subtitle="Dated observations and privately stored field photographs"
            >
              {loading ? (
                <LoadingState message="Loading monitoring logs..." />
              ) : error ? (
                <ErrorState
                  message={error}
                  onRetry={() => selectedCropId && void loadLogs(selectedCropId)}
                />
              ) : logs.length === 0 ? (
                <EmptyState
                  title="No Monitoring Logs Yet"
                  description="Record your first field observation above to start tracking crop health."
                />
              ) : (
                <div className="form-stack">
                  {logs.map((log) => (
                    <div
                      key={log.id}
                      className="ui-card"
                      style={{ padding: "1rem" }}
                    >
                      <div className="ui-card-header">
                        <div>
                          <strong>
                            {new Date(log.observedAt).toLocaleString()}
                          </strong>
                          {log.growthStage && (
                            <span className="muted"> • Stage: {log.growthStage}</span>
                          )}
                        </div>
                        <div className="row-gap">
                          <StatusBadge
                            tone={
                              log.healthStatus === "HEALTHY"
                                ? "success"
                                : log.healthStatus === "MODERATE_STRESS"
                                  ? "warning"
                                  : "error"
                            }
                          >
                            {log.healthStatus}
                          </StatusBadge>
                          <Button
                            variant="danger"
                            onClick={() => void handleDeleteLog(log.id)}
                          >
                            Delete Log
                          </Button>
                        </div>
                      </div>

                      <div className="muted" style={{ marginBottom: "0.75rem" }}>
                        {log.soilMoisturePct != null && (
                          <span>Soil Moisture: {log.soilMoisturePct}% • </span>
                        )}
                        {log.diseaseRefName && (
                          <span>Ref: {log.diseaseRefName} • </span>
                        )}
                        {log.diseaseObserved && (
                          <span>Disease: {log.diseaseObserved} • </span>
                        )}
                        {log.pestObserved && (
                          <span>Pest: {log.pestObserved}</span>
                        )}
                      </div>

                      {log.actionTaken && (
                        <p style={{ margin: "0.25rem 0" }}>
                          <strong>Action:</strong> {log.actionTaken}
                        </p>
                      )}
                      {log.notes && (
                        <p className="muted" style={{ margin: "0.25rem 0 0.75rem" }}>
                          Notes: {log.notes}
                        </p>
                      )}

                      {log.images.length > 0 && (
                        <div className="row-gap" style={{ marginBottom: "0.85rem" }}>
                          {log.images.map((img) => (
                            <div
                              key={img.id}
                              style={{
                                display: "flex",
                                flexDirection: "column",
                                gap: "0.35rem",
                              }}
                            >
                              <AuthorizedImage
                                imageId={img.id}
                                alt={img.caption ?? img.originalFilename}
                              />
                              <span className="muted" style={{ fontSize: "0.78rem" }}>
                                {img.caption ?? img.originalFilename}
                              </span>
                              <Button
                                variant="ghost"
                                onClick={() => void handleDeleteImage(img.id)}
                              >
                                Remove Photo
                              </Button>
                            </div>
                          ))}
                        </div>
                      )}

                      <div className="form-grid" style={{ alignItems: "end" }}>
                        <div className="ui-field">
                          <label
                            className="ui-field-label"
                            htmlFor={`photo-${log.id}`}
                          >
                            Attach Crop Photo (JPG/PNG/WEBP, max 5 MB)
                          </label>
                          <input
                            id={`photo-${log.id}`}
                            type="file"
                            accept=".jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp"
                            onChange={(e) => {
                              const file = e.target.files?.[0] ?? null;
                              setUploadFiles((prev) => ({
                                ...prev,
                                [log.id]: file,
                              }));
                            }}
                          />
                        </div>
                        <TextInput
                          label="Photo Caption (Optional)"
                          value={uploadCaptions[log.id] ?? ""}
                          onChange={(e) =>
                            setUploadCaptions((prev) => ({
                              ...prev,
                              [log.id]: e.target.value,
                            }))
                          }
                        />
                        <div>
                          <Button
                            variant="secondary"
                            loading={uploadingLogId === log.id}
                            onClick={() => void handleUploadImage(log.id)}
                          >
                            Upload Photo
                          </Button>
                        </div>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </Card>
          </>
        )}

        <Card
          title="Disease & Pest Informational Reference Knowledge Base"
          subtitle="Search reference symptoms, preventive practices, and corrective guidance."
        >
          <div className="form-stack">
            <div className="form-grid">
              <TextInput
                label="Search Name, Crop, or Symptom"
                value={kbSearch}
                onChange={(e) => void handleFilterKb(kbType, e.target.value)}
                placeholder="e.g., blight, rice, aphids..."
              />
              <SelectInput
                label="Filter Type"
                value={kbType}
                options={[
                  { value: "", label: "All Entries" },
                  { value: "DISEASE", label: "Diseases" },
                  { value: "PEST", label: "Pests" },
                ]}
                onChange={(e) =>
                  void handleFilterKb(
                    e.target.value as DiseasePestEntryType | "",
                    kbSearch
                  )
                }
              />
            </div>

            <DataTable
              caption="Disease and pest reference guide"
              columns={kbColumns}
              rows={kbEntries}
              rowKey={(r) => r.id}
              emptyTitle="No Matching Reference Entries"
              emptyDescription="Try another search term or clear the type filter."
            />
          </div>
        </Card>
      </div>
    </WorkspaceLayout>
  );
}

import { useCallback, useEffect, useState, type FormEvent } from "react";
import { adminApi } from "../api/adminApi";
import { ApiClientError } from "../api/client";
import { soilApi } from "../api/soilApi";
import {
  Button,
  Card,
  DataTable,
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
  AdminDiseasePest,
  AdminMasterCrop,
  DiseasePestEntryType,
} from "../types/admin";
import type { SoilBenchmark } from "../types/soil";

type RefTab = "CROPS" | "SOILS" | "DISEASES";

export function AdminReferenceDataPage() {
  const { showToast } = useToast();
  const [tab, setTab] = useState<RefTab>("CROPS");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [crops, setCrops] = useState<AdminMasterCrop[]>([]);
  const [soils, setSoils] = useState<SoilBenchmark[]>([]);
  const [diseases, setDiseases] = useState<AdminDiseasePest[]>([]);

  // Master crop form
  const [cropEditId, setCropEditId] = useState<number | null>(null);
  const [cropName, setCropName] = useState("");
  const [category, setCategory] = useState("");
  const [season, setSeason] = useState("");
  const [durationDays, setDurationDays] = useState("");
  const [guidelines, setGuidelines] = useState("");

  // Soil form
  const [soilEditId, setSoilEditId] = useState<number | null>(null);
  const [soilType, setSoilType] = useState("");
  const [retention, setRetention] = useState("");
  const [soilPhMin, setSoilPhMin] = useState("");
  const [soilPhMax, setSoilPhMax] = useState("");
  const [soilDesc, setSoilDesc] = useState("");

  // Disease/pest form
  const [kbEditId, setKbEditId] = useState<number | null>(null);
  const [kbType, setKbType] = useState<DiseasePestEntryType>("DISEASE");
  const [kbName, setKbName] = useState("");
  const [kbCrops, setKbCrops] = useState("");
  const [kbSymptoms, setKbSymptoms] = useState("");
  const [kbPreventive, setKbPreventive] = useState("");
  const [kbCorrective, setKbCorrective] = useState("");

  const [saving, setSaving] = useState(false);

  const loadAll = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [c, s, d] = await Promise.all([
        adminApi.listMasterCrops(),
        soilApi.adminListBenchmarks(),
        adminApi.listDiseasesPests(),
      ]);
      setCrops(c);
      setSoils(s);
      setDiseases(d);
    } catch (err) {
      setError(
        err instanceof ApiClientError
          ? err.message
          : "Failed to load reference catalogs."
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadAll();
  }, [loadAll]);

  const handleSaveCrop = async (e: FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      const payload = {
        cropName,
        category: category || null,
        typicalSeason: season || null,
        typicalDurationDays: durationDays ? Number(durationDays) : null,
        cultivationGuidelines: guidelines || null,
        active: true,
      };
      if (cropEditId !== null) {
        await adminApi.updateMasterCrop(cropEditId, payload);
        showToast({ variant: "success", title: "Master crop updated" });
      } else {
        await adminApi.createMasterCrop(payload);
        showToast({ variant: "success", title: "Master crop added" });
      }
      setCropEditId(null);
      setCropName("");
      setCategory("");
      setSeason("");
      setDurationDays("");
      setGuidelines("");
      await loadAll();
    } catch (err) {
      showToast({
        variant: "error",
        title: "Save failed",
        message: err instanceof ApiClientError ? err.message : "Failed.",
      });
    } finally {
      setSaving(false);
    }
  };

  const handleSaveSoil = async (e: FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      const payload = {
        soilType,
        waterRetentionClass: retention || null,
        idealPhMin: soilPhMin ? Number(soilPhMin) : null,
        idealPhMax: soilPhMax ? Number(soilPhMax) : null,
        description: soilDesc || null,
        active: true,
      };
      if (soilEditId !== null) {
        await soilApi.adminUpdateBenchmark(soilEditId, payload);
        showToast({ variant: "success", title: "Soil benchmark updated" });
      } else {
        await soilApi.adminCreateBenchmark(payload);
        showToast({ variant: "success", title: "Soil benchmark added" });
      }
      setSoilEditId(null);
      setSoilType("");
      setRetention("");
      setSoilPhMin("");
      setSoilPhMax("");
      setSoilDesc("");
      await loadAll();
    } catch (err) {
      showToast({
        variant: "error",
        title: "Save failed",
        message: err instanceof ApiClientError ? err.message : "Failed.",
      });
    } finally {
      setSaving(false);
    }
  };

  const handleSaveKb = async (e: FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      const payload = {
        entryType: kbType,
        name: kbName,
        affectedCrops: kbCrops || null,
        symptoms: kbSymptoms || null,
        preventiveMeasures: kbPreventive || null,
        correctiveMeasures: kbCorrective || null,
        active: true,
      };
      if (kbEditId !== null) {
        await adminApi.updateDiseasePest(kbEditId, payload);
        showToast({ variant: "success", title: "Reference entry updated" });
      } else {
        await adminApi.createDiseasePest(payload);
        showToast({ variant: "success", title: "Reference entry added" });
      }
      setKbEditId(null);
      setKbName("");
      setKbCrops("");
      setKbSymptoms("");
      setKbPreventive("");
      setKbCorrective("");
      await loadAll();
    } catch (err) {
      showToast({
        variant: "error",
        title: "Save failed",
        message: err instanceof ApiClientError ? err.message : "Failed.",
      });
    } finally {
      setSaving(false);
    }
  };

  const cropCols: DataColumn<AdminMasterCrop>[] = [
    { key: "name", header: "Crop", render: (c) => <strong>{c.cropName}</strong> },
    { key: "cat", header: "Category", render: (c) => c.category ?? "—" },
    { key: "season", header: "Season", render: (c) => c.typicalSeason ?? "—" },
    {
      key: "days",
      header: "Duration",
      render: (c) => (c.typicalDurationDays ? `${c.typicalDurationDays} days` : "—"),
    },
    {
      key: "actions",
      header: "Edit",
      render: (c) => (
        <Button
          variant="secondary"
          onClick={() => {
            setCropEditId(c.id);
            setCropName(c.cropName);
            setCategory(c.category ?? "");
            setSeason(c.typicalSeason ?? "");
            setDurationDays(
              c.typicalDurationDays != null ? String(c.typicalDurationDays) : ""
            );
            setGuidelines(c.cultivationGuidelines ?? "");
          }}
        >
          Edit
        </Button>
      ),
    },
  ];

  const soilCols: DataColumn<SoilBenchmark>[] = [
    { key: "type", header: "Soil Type", render: (s) => <strong>{s.soilType}</strong> },
    { key: "ret", header: "Retention", render: (s) => s.waterRetentionClass ?? "—" },
    {
      key: "ph",
      header: "Ideal pH",
      render: (s) => `${s.idealPhMin ?? "—"} – ${s.idealPhMax ?? "—"}`,
    },
    {
      key: "actions",
      header: "Edit",
      render: (s) => (
        <Button
          variant="secondary"
          onClick={() => {
            setSoilEditId(s.id);
            setSoilType(s.soilType);
            setRetention(s.waterRetentionClass ?? "");
            setSoilPhMin(s.idealPhMin != null ? String(s.idealPhMin) : "");
            setSoilPhMax(s.idealPhMax != null ? String(s.idealPhMax) : "");
            setSoilDesc(s.description ?? "");
          }}
        >
          Edit
        </Button>
      ),
    },
  ];

  const kbCols: DataColumn<AdminDiseasePest>[] = [
    {
      key: "type",
      header: "Type",
      render: (d) => <StatusBadge tone="primary">{d.entryType}</StatusBadge>,
    },
    { key: "name", header: "Name", render: (d) => <strong>{d.name}</strong> },
    { key: "crops", header: "Affected Crops", render: (d) => d.affectedCrops ?? "—" },
    {
      key: "actions",
      header: "Edit",
      render: (d) => (
        <Button
          variant="secondary"
          onClick={() => {
            setKbEditId(d.id);
            setKbType(d.entryType);
            setKbName(d.name);
            setKbCrops(d.affectedCrops ?? "");
            setKbSymptoms(d.symptoms ?? "");
            setKbPreventive(d.preventiveMeasures ?? "");
            setKbCorrective(d.correctiveMeasures ?? "");
          }}
        >
          Edit
        </Button>
      ),
    },
  ];

  return (
    <WorkspaceLayout title="Reference Data Catalogs">
      <div className="form-stack">
        <Card title="Select Catalog">
          <div className="row-gap">
            <Button
              variant={tab === "CROPS" ? "primary" : "secondary"}
              onClick={() => setTab("CROPS")}
            >
              Master Crop Catalog ({crops.length})
            </Button>
            <Button
              variant={tab === "SOILS" ? "primary" : "secondary"}
              onClick={() => setTab("SOILS")}
            >
              Soil Benchmarks ({soils.length})
            </Button>
            <Button
              variant={tab === "DISEASES" ? "primary" : "secondary"}
              onClick={() => setTab("DISEASES")}
            >
              Disease &amp; Pest KB ({diseases.length})
            </Button>
          </div>
        </Card>

        {loading ? (
          <LoadingState message="Loading reference catalogs..." />
        ) : error ? (
          <ErrorState message={error} onRetry={() => void loadAll()} />
        ) : tab === "CROPS" ? (
          <>
            <Card title={cropEditId ? "Edit Master Crop" : "Add Master Crop"}>
              <form onSubmit={handleSaveCrop} className="form-stack">
                <div className="form-grid">
                  <TextInput
                    label="Crop Name"
                    required
                    value={cropName}
                    onChange={(e) => setCropName(e.target.value)}
                  />
                  <TextInput
                    label="Category"
                    value={category}
                    onChange={(e) => setCategory(e.target.value)}
                    placeholder="CEREAL, VEGETABLE, PULSE"
                  />
                  <TextInput
                    label="Typical Season"
                    value={season}
                    onChange={(e) => setSeason(e.target.value)}
                    placeholder="KHARIF, RABI"
                  />
                  <TextInput
                    label="Duration (Days)"
                    type="number"
                    min="1"
                    value={durationDays}
                    onChange={(e) => setDurationDays(e.target.value)}
                  />
                </div>
                <TextArea
                  label="Cultivation Guidelines"
                  rows={2}
                  value={guidelines}
                  onChange={(e) => setGuidelines(e.target.value)}
                />
                <div className="row-gap">
                  <Button type="submit" loading={saving}>
                    {cropEditId ? "Update Crop" : "Add Crop"}
                  </Button>
                  {cropEditId && (
                    <Button variant="ghost" onClick={() => setCropEditId(null)}>
                      Cancel
                    </Button>
                  )}
                </div>
              </form>
            </Card>
            <Card title="Master Crop Catalog">
              <DataTable caption="Master crops" columns={cropCols} rows={crops} rowKey={(c) => c.id} />
            </Card>
          </>
        ) : tab === "SOILS" ? (
          <>
            <Card title={soilEditId ? "Edit Soil Benchmark" : "Add Soil Benchmark"}>
              <form onSubmit={handleSaveSoil} className="form-stack">
                <div className="form-grid">
                  <TextInput
                    label="Soil Type"
                    required
                    value={soilType}
                    onChange={(e) => setSoilType(e.target.value)}
                  />
                  <TextInput
                    label="Water Retention Class"
                    value={retention}
                    onChange={(e) => setRetention(e.target.value)}
                  />
                  <TextInput
                    label="Ideal pH Min"
                    type="number"
                    step="0.01"
                    value={soilPhMin}
                    onChange={(e) => setSoilPhMin(e.target.value)}
                  />
                  <TextInput
                    label="Ideal pH Max"
                    type="number"
                    step="0.01"
                    value={soilPhMax}
                    onChange={(e) => setSoilPhMax(e.target.value)}
                  />
                </div>
                <TextArea
                  label="Description"
                  rows={2}
                  value={soilDesc}
                  onChange={(e) => setSoilDesc(e.target.value)}
                />
                <div className="row-gap">
                  <Button type="submit" loading={saving}>
                    {soilEditId ? "Update Soil" : "Add Soil"}
                  </Button>
                  {soilEditId && (
                    <Button variant="ghost" onClick={() => setSoilEditId(null)}>
                      Cancel
                    </Button>
                  )}
                </div>
              </form>
            </Card>
            <Card title="Soil Reference Benchmarks">
              <DataTable caption="Soil benchmarks" columns={soilCols} rows={soils} rowKey={(s) => s.id} />
            </Card>
          </>
        ) : (
          <>
            <Card title={kbEditId ? "Edit Disease / Pest Entry" : "Add Disease / Pest Entry"}>
              <form onSubmit={handleSaveKb} className="form-stack">
                <div className="form-grid">
                  <SelectInput
                    label="Entry Type"
                    value={kbType}
                    options={[
                      { value: "DISEASE", label: "DISEASE" },
                      { value: "PEST", label: "PEST" },
                    ]}
                    onChange={(e) => setKbType(e.target.value as DiseasePestEntryType)}
                  />
                  <TextInput
                    label="Name"
                    required
                    value={kbName}
                    onChange={(e) => setKbName(e.target.value)}
                  />
                  <TextInput
                    label="Affected Crops"
                    value={kbCrops}
                    onChange={(e) => setKbCrops(e.target.value)}
                  />
                </div>
                <TextArea
                  label="Symptoms"
                  rows={2}
                  value={kbSymptoms}
                  onChange={(e) => setKbSymptoms(e.target.value)}
                />
                <TextArea
                  label="Preventive Measures"
                  rows={2}
                  value={kbPreventive}
                  onChange={(e) => setKbPreventive(e.target.value)}
                />
                <TextArea
                  label="Corrective Measures"
                  rows={2}
                  value={kbCorrective}
                  onChange={(e) => setKbCorrective(e.target.value)}
                />
                <div className="row-gap">
                  <Button type="submit" loading={saving}>
                    {kbEditId ? "Update Entry" : "Add Entry"}
                  </Button>
                  {kbEditId && (
                    <Button variant="ghost" onClick={() => setKbEditId(null)}>
                      Cancel
                    </Button>
                  )}
                </div>
              </form>
            </Card>
            <Card title="Disease & Pest Knowledge Base">
              <DataTable caption="Disease and pest KB" columns={kbCols} rows={diseases} rowKey={(d) => d.id} />
            </Card>
          </>
        )}
      </div>
    </WorkspaceLayout>
  );
}

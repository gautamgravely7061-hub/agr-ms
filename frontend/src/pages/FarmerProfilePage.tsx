import { useCallback, useEffect, useState, type FormEvent } from "react";
import { Link } from "react-router-dom";
import { authApi } from "../api/authApi";
import { ApiClientError } from "../api/client";
import { farmerApi } from "../api/farmerApi";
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
import type { ProfileResponse } from "../types/auth";
import type { AreaUnit, FarmPlot } from "../types/farmer";

const AREA_UNITS: { value: AreaUnit; label: string }[] = [
  { value: "ACRE", label: "Acre" },
  { value: "HECTARE", label: "Hectare" },
  { value: "SQ_METER", label: "Sq. Meter" },
];

export function FarmerProfilePage() {
  const { showToast } = useToast();
  const [profile, setProfile] = useState<ProfileResponse | null>(null);
  const [plots, setPlots] = useState<FarmPlot[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Profile form state
  const [fullName, setFullName] = useState("");
  const [phone, setPhone] = useState("");
  const [addressLine, setAddressLine] = useState("");
  const [district, setDistrict] = useState("");
  const [stateName, setStateName] = useState("");
  const [country, setCountry] = useState("India");
  const [latitude, setLatitude] = useState("");
  const [longitude, setLongitude] = useState("");
  const [savingProfile, setSavingProfile] = useState(false);

  // Plot form state
  const [editingPlotId, setEditingPlotId] = useState<number | null>(null);
  const [plotName, setPlotName] = useState("");
  const [areaValue, setAreaValue] = useState("");
  const [areaUnit, setAreaUnit] = useState<AreaUnit>("ACRE");
  const [irrigationSource, setIrrigationSource] = useState("");
  const [plotNotes, setPlotNotes] = useState("");
  const [savingPlot, setSavingPlot] = useState(false);

  const loadData = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [profileData, plotList] = await Promise.all([
        authApi.getMyProfile(),
        farmerApi.listPlots(),
      ]);
      setProfile(profileData);
      setFullName(profileData.fullName ?? "");
      setPhone(profileData.phone ?? "");
      setAddressLine(profileData.addressLine ?? "");
      setDistrict(profileData.district ?? "");
      setStateName(profileData.state ?? "");
      setCountry(profileData.country ?? "India");
      setLatitude(
        profileData.latitude != null ? String(profileData.latitude) : ""
      );
      setLongitude(
        profileData.longitude != null ? String(profileData.longitude) : ""
      );
      setPlots(plotList);
    } catch (err) {
      setError(
        err instanceof ApiClientError ? err.message : "Failed to load profile."
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadData();
  }, [loadData]);

  const handleSaveProfile = async (e: FormEvent) => {
    e.preventDefault();
    setSavingProfile(true);
    setError(null);
    try {
      const updated = await authApi.updateMyProfile({
        fullName,
        phone: phone || null,
        addressLine: addressLine || null,
        district: district || null,
        state: stateName || null,
        country: country || "India",
        latitude: latitude.trim() ? Number(latitude) : null,
        longitude: longitude.trim() ? Number(longitude) : null,
      });
      setProfile(updated);
      showToast({
        variant: "success",
        title: "Profile saved",
        message: "Your farm profile and location details were updated.",
      });
    } catch (err) {
      const msg =
        err instanceof ApiClientError ? err.message : "Failed to save profile.";
      setError(msg);
      showToast({ variant: "error", title: "Save failed", message: msg });
    } finally {
      setSavingProfile(false);
    }
  };

  const resetPlotForm = () => {
    setEditingPlotId(null);
    setPlotName("");
    setAreaValue("");
    setAreaUnit("ACRE");
    setIrrigationSource("");
    setPlotNotes("");
  };

  const startEditPlot = (plot: FarmPlot) => {
    setEditingPlotId(plot.id);
    setPlotName(plot.plotName);
    setAreaValue(String(plot.areaValue));
    setAreaUnit(plot.areaUnit);
    setIrrigationSource(plot.irrigationSource ?? "");
    setPlotNotes(plot.notes ?? "");
  };

  const handleSavePlot = async (e: FormEvent) => {
    e.preventDefault();
    setSavingPlot(true);
    try {
      const payload = {
        plotName,
        areaValue: Number(areaValue),
        areaUnit,
        irrigationSource: irrigationSource || null,
        notes: plotNotes || null,
      };
      if (editingPlotId !== null) {
        await farmerApi.updatePlot(editingPlotId, payload);
        showToast({ variant: "success", title: "Plot updated" });
      } else {
        await farmerApi.createPlot(payload);
        showToast({ variant: "success", title: "Plot added" });
      }
      resetPlotForm();
      setPlots(await farmerApi.listPlots());
    } catch (err) {
      showToast({
        variant: "error",
        title: "Plot save failed",
        message:
          err instanceof ApiClientError ? err.message : "Could not save plot.",
      });
    } finally {
      setSavingPlot(false);
    }
  };

  const handleDeletePlot = async (plotId: number) => {
    try {
      await farmerApi.deletePlot(plotId);
      setPlots((prev) => prev.filter((p) => p.id !== plotId));
      if (editingPlotId === plotId) resetPlotForm();
      showToast({ variant: "success", title: "Plot deleted" });
    } catch (err) {
      showToast({
        variant: "error",
        title: "Cannot delete plot",
        message:
          err instanceof ApiClientError ? err.message : "Delete failed.",
      });
    }
  };

  const plotColumns: DataColumn<FarmPlot>[] = [
    { key: "plotName", header: "Plot Name", render: (p) => <strong>{p.plotName}</strong> },
    {
      key: "area",
      header: "Area",
      render: (p) => `${p.areaValue} ${p.areaUnit}`,
    },
    {
      key: "irrigation",
      header: "Irrigation",
      render: (p) => p.irrigationSource ?? "—",
    },
    {
      key: "actions",
      header: "Actions",
      render: (p) => (
        <div className="row-gap">
          <Button variant="secondary" onClick={() => startEditPlot(p)}>
            Edit
          </Button>
          <Button variant="danger" onClick={() => void handleDeletePlot(p.id)}>
            Delete
          </Button>
        </div>
      ),
    },
  ];

  return (
    <WorkspaceLayout title="My Farm Profile">
      {loading ? (
        <LoadingState message="Loading farmer profile and plots..." />
      ) : error && !profile ? (
        <ErrorState message={error} onRetry={() => void loadData()} />
      ) : (
        <div className="form-stack">
          <Card
            title="Account & Farm Location"
            subtitle={profile ? `Signed in as ${profile.email}` : undefined}
            action={
              profile && (
                <StatusBadge tone="success">{profile.status}</StatusBadge>
              )
            }
          >
            <form onSubmit={handleSaveProfile} className="form-stack">
              {error && <ErrorState message={error} />}

              <div className="form-grid">
                <TextInput
                  label="Full Name"
                  required
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                />
                <TextInput
                  label="Phone"
                  value={phone}
                  onChange={(e) => setPhone(e.target.value)}
                />
              </div>

              <TextInput
                label="Address"
                value={addressLine}
                onChange={(e) => setAddressLine(e.target.value)}
              />

              <div className="form-grid">
                <TextInput
                  label="District"
                  value={district}
                  onChange={(e) => setDistrict(e.target.value)}
                />
                <TextInput
                  label="State"
                  value={stateName}
                  onChange={(e) => setStateName(e.target.value)}
                />
                <TextInput
                  label="Country"
                  value={country}
                  onChange={(e) => setCountry(e.target.value)}
                />
              </div>

              <div className="form-grid">
                <TextInput
                  label="Latitude"
                  type="number"
                  step="0.000001"
                  hint="Used for local weather forecasts"
                  value={latitude}
                  onChange={(e) => setLatitude(e.target.value)}
                />
                <TextInput
                  label="Longitude"
                  type="number"
                  step="0.000001"
                  hint="Used for local weather forecasts"
                  value={longitude}
                  onChange={(e) => setLongitude(e.target.value)}
                />
              </div>

              <div>
                <Button type="submit" loading={savingProfile}>
                  Save Profile
                </Button>
              </div>
            </form>
          </Card>

          <Card
            title={editingPlotId !== null ? "Edit Farm Plot" : "My Farm Plots"}
            subtitle="Manage cultivated plots associated with your farm account."
            action={
              <Link to="/farmer/plots" className="ui-btn ui-btn-secondary">
                Open Full Plot Workspace →
              </Link>
            }
          >
            <div className="form-stack">
              <form onSubmit={handleSavePlot} className="form-stack">
                <div className="form-grid">
                  <TextInput
                    label="Plot Name"
                    required
                    value={plotName}
                    onChange={(e) => setPlotName(e.target.value)}
                    placeholder="e.g., East Irrigated Plot"
                  />
                  <TextInput
                    label="Area"
                    type="number"
                    step="0.01"
                    min="0.01"
                    required
                    value={areaValue}
                    onChange={(e) => setAreaValue(e.target.value)}
                  />
                  <SelectInput
                    label="Unit"
                    value={areaUnit}
                    options={AREA_UNITS}
                    onChange={(e) => setAreaUnit(e.target.value as AreaUnit)}
                  />
                </div>

                <TextInput
                  label="Irrigation Source"
                  value={irrigationSource}
                  onChange={(e) => setIrrigationSource(e.target.value)}
                  placeholder="e.g., Drip + Borewell, Canal, Rainfed"
                />

                <TextArea
                  label="Plot Notes"
                  rows={2}
                  value={plotNotes}
                  onChange={(e) => setPlotNotes(e.target.value)}
                />

                <div className="row-gap">
                  <Button type="submit" loading={savingPlot}>
                    {editingPlotId !== null ? "Update Plot" : "Add Plot"}
                  </Button>
                  {editingPlotId !== null && (
                    <Button variant="ghost" onClick={resetPlotForm}>
                      Cancel Edit
                    </Button>
                  )}
                </div>
              </form>

              <DataTable
                caption="Farmer plots"
                columns={plotColumns}
                rows={plots}
                rowKey={(p) => p.id}
                emptyTitle="No Farm Plots Added"
                emptyDescription="Use the form above to add your first farm plot."
              />
            </div>
          </Card>
        </div>
      )}
    </WorkspaceLayout>
  );
}

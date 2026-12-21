import { useCallback, useEffect, useState, type FormEvent } from "react";
import { adminApi } from "../api/adminApi";
import { ApiClientError } from "../api/client";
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
import type { AccountStatus, AdminFarmerSummary } from "../types/admin";
import type { PagedResponse } from "../types/crop";

export function AdminFarmersPage() {
  const { showToast } = useToast();
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState<AccountStatus | "">("");
  const [page, setPage] = useState(0);
  const [farmersPage, setFarmersPage] =
    useState<PagedResponse<AdminFarmerSummary> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Edit state
  const [editingFarmer, setEditingFarmer] = useState<AdminFarmerSummary | null>(null);
  const [fullName, setFullName] = useState("");
  const [phone, setPhone] = useState("");
  const [district, setDistrict] = useState("");
  const [stateName, setStateName] = useState("");
  const [status, setStatus] = useState<AccountStatus>("ACTIVE");
  const [emailVerified, setEmailVerified] = useState(false);
  const [saving, setSaving] = useState(false);

  // Destructive delete confirmation
  const [confirmDeleteId, setConfirmDeleteId] = useState<number | null>(null);

  const loadFarmers = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      setFarmersPage(await adminApi.listFarmers(search, statusFilter, page, 10));
    } catch (err) {
      setError(
        err instanceof ApiClientError ? err.message : "Failed to load farmers."
      );
    } finally {
      setLoading(false);
    }
  }, [search, statusFilter, page]);

  useEffect(() => {
    void loadFarmers();
  }, [loadFarmers]);

  const startEdit = (f: AdminFarmerSummary) => {
    setEditingFarmer(f);
    setFullName(f.fullName);
    setPhone(f.phone ?? "");
    setDistrict(f.district ?? "");
    setStateName(f.state ?? "");
    setStatus(f.status);
    setEmailVerified(f.emailVerified);
  };

  const handleSaveEdit = async (e: FormEvent) => {
    e.preventDefault();
    if (!editingFarmer) return;
    setSaving(true);
    try {
      await adminApi.updateFarmer(editingFarmer.userId, {
        fullName,
        phone: phone || null,
        district: district || null,
        state: stateName || null,
        status,
        emailVerified,
      });
      setEditingFarmer(null);
      showToast({ variant: "success", title: "Farmer account updated" });
      await loadFarmers();
    } catch (err) {
      showToast({
        variant: "error",
        title: "Update failed",
        message: err instanceof ApiClientError ? err.message : "Update failed.",
      });
    } finally {
      setSaving(false);
    }
  };

  const handleQuickStatus = async (
    f: AdminFarmerSummary,
    nextStatus: AccountStatus,
    verify?: boolean
  ) => {
    try {
      await adminApi.updateFarmerStatus(f.userId, nextStatus, verify);
      showToast({ variant: "success", title: `Status set to ${nextStatus}` });
      await loadFarmers();
    } catch (err) {
      showToast({
        variant: "error",
        title: "Action failed",
        message: err instanceof ApiClientError ? err.message : "Failed.",
      });
    }
  };

  const handleDelete = async (userId: number) => {
    try {
      await adminApi.deleteFarmer(userId);
      setConfirmDeleteId(null);
      if (editingFarmer?.userId === userId) setEditingFarmer(null);
      showToast({ variant: "success", title: "Farmer account removed" });
      await loadFarmers();
    } catch (err) {
      showToast({
        variant: "error",
        title: "Delete failed",
        message: err instanceof ApiClientError ? err.message : "Delete failed.",
      });
    }
  };

  const columns: DataColumn<AdminFarmerSummary>[] = [
    {
      key: "farmer",
      header: "Farmer",
      render: (f) => (
        <div>
          <strong>{f.fullName}</strong>
          <div className="muted">{f.email}</div>
        </div>
      ),
    },
    {
      key: "region",
      header: "Location",
      render: (f) =>
        [f.district, f.state].filter(Boolean).join(", ") || "—",
    },
    {
      key: "activity",
      header: "Activity",
      render: (f) =>
        `${f.totalPlots} plots • ${f.activeCrops}/${f.totalCrops} crops • ${f.totalRecommendations} AI`,
    },
    {
      key: "status",
      header: "Status",
      render: (f) => (
        <div className="row-gap">
          <StatusBadge
            tone={
              f.status === "ACTIVE"
                ? "success"
                : f.status === "SUSPENDED"
                  ? "error"
                  : "warning"
            }
          >
            {f.status}
          </StatusBadge>
          {f.emailVerified && <StatusBadge tone="primary">VERIFIED</StatusBadge>}
        </div>
      ),
    },
    {
      key: "actions",
      header: "Governance Actions",
      render: (f) => (
        <div className="row-gap">
          <Button variant="secondary" onClick={() => startEdit(f)}>
            Edit
          </Button>
          {!f.emailVerified && (
            <Button
              variant="secondary"
              onClick={() => void handleQuickStatus(f, "ACTIVE", true)}
            >
              Verify
            </Button>
          )}
          {f.status !== "SUSPENDED" ? (
            <Button
              variant="ghost"
              onClick={() => void handleQuickStatus(f, "SUSPENDED")}
            >
              Suspend
            </Button>
          ) : (
            <Button
              variant="secondary"
              onClick={() => void handleQuickStatus(f, "ACTIVE")}
            >
              Reactivate
            </Button>
          )}
          {confirmDeleteId === f.userId ? (
            <>
              <Button
                variant="danger"
                onClick={() => void handleDelete(f.userId)}
              >
                Confirm Delete
              </Button>
              <Button variant="ghost" onClick={() => setConfirmDeleteId(null)}>
                Cancel
              </Button>
            </>
          ) : (
            <Button
              variant="danger"
              onClick={() => setConfirmDeleteId(f.userId)}
            >
              Remove
            </Button>
          )}
        </div>
      ),
    },
  ];

  return (
    <WorkspaceLayout title="Farmer Directory & Governance">
      <div className="form-stack">
        {editingFarmer && (
          <Card
            title={`Edit Farmer: ${editingFarmer.email}`}
            subtitle="Update farmer profile metadata, verification, and account status."
          >
            <form onSubmit={handleSaveEdit} className="form-stack">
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
              </div>

              <div className="form-grid">
                <SelectInput
                  label="Account Status"
                  value={status}
                  options={[
                    { value: "ACTIVE", label: "ACTIVE" },
                    { value: "PENDING", label: "PENDING" },
                    { value: "SUSPENDED", label: "SUSPENDED" },
                  ]}
                  onChange={(e) => setStatus(e.target.value as AccountStatus)}
                />
                <SelectInput
                  label="Verification"
                  value={emailVerified ? "true" : "false"}
                  options={[
                    { value: "true", label: "Verified" },
                    { value: "false", label: "Unverified" },
                  ]}
                  onChange={(e) => setEmailVerified(e.target.value === "true")}
                />
              </div>

              <div className="row-gap">
                <Button type="submit" loading={saving}>
                  Save Changes
                </Button>
                <Button
                  variant="ghost"
                  onClick={() => setEditingFarmer(null)}
                >
                  Cancel
                </Button>
              </div>
            </form>
          </Card>
        )}

        <Card title="Registered Farmers">
          <div className="form-stack">
            <div className="form-grid">
              <TextInput
                label="Search Name, Email, District, or State"
                value={search}
                onChange={(e) => {
                  setSearch(e.target.value);
                  setPage(0);
                }}
              />
              <SelectInput
                label="Account Status"
                value={statusFilter}
                options={[
                  { value: "", label: "All Statuses" },
                  { value: "ACTIVE", label: "Active" },
                  { value: "PENDING", label: "Pending" },
                  { value: "SUSPENDED", label: "Suspended" },
                ]}
                onChange={(e) => {
                  setStatusFilter(e.target.value as AccountStatus | "");
                  setPage(0);
                }}
              />
            </div>

            {loading ? (
              <LoadingState message="Loading farmer directory..." />
            ) : error ? (
              <ErrorState message={error} onRetry={() => void loadFarmers()} />
            ) : (
              <>
                <DataTable
                  caption="Farmer accounts"
                  columns={columns}
                  rows={farmersPage?.items ?? []}
                  rowKey={(f) => f.userId}
                  emptyTitle="No Matching Farmers"
                  emptyDescription="Try clearing search or status filters."
                />
                {farmersPage && farmersPage.totalPages > 1 && (
                  <div className="row-gap" style={{ justifyContent: "space-between" }}>
                    <span className="muted">
                      Page {farmersPage.page + 1} of {farmersPage.totalPages} (
                      {farmersPage.totalElements} farmers)
                    </span>
                    <div className="row-gap">
                      <Button
                        variant="secondary"
                        disabled={farmersPage.page === 0}
                        onClick={() => setPage((p) => Math.max(0, p - 1))}
                      >
                        Previous
                      </Button>
                      <Button
                        variant="secondary"
                        disabled={farmersPage.page + 1 >= farmersPage.totalPages}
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

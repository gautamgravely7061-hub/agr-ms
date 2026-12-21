import { useCallback, useEffect, useState } from "react";
import { adminApi } from "../api/adminApi";
import { ApiClientError } from "../api/client";
import {
  AiSparkIcon,
  Button,
  Card,
  CropIcon,
  DataTable,
  ErrorState,
  LoadingState,
  StatusBadge,
  SupportIcon,
  type DataColumn,
} from "../components/ui";
import { WorkspaceLayout } from "../layouts/WorkspaceLayout";
import type { AdminAuditLog, AdminOverview } from "../types/admin";
import type { PagedResponse } from "../types/crop";

export function AdminPortalPage() {
  const [overview, setOverview] = useState<AdminOverview | null>(null);
  const [auditPage, setAuditPage] = useState<PagedResponse<AdminAuditLog> | null>(null);
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadAdminData = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [ov, logs] = await Promise.all([
        adminApi.getOverview(),
        adminApi.listAuditLogs(page, 10),
      ]);
      setOverview(ov);
      setAuditPage(logs);
    } catch (err) {
      setError(
        err instanceof ApiClientError
          ? err.message
          : "Failed to load admin overview."
      );
    } finally {
      setLoading(false);
    }
  }, [page]);

  useEffect(() => {
    void loadAdminData();
  }, [loadAdminData]);

  const auditColumns: DataColumn<AdminAuditLog>[] = [
    {
      key: "createdAt",
      header: "Timestamp",
      render: (a) => new Date(a.createdAt).toLocaleString(),
    },
    { key: "actor", header: "Actor", render: (a) => a.actorEmail },
    {
      key: "action",
      header: "Action",
      render: (a) => <StatusBadge tone="primary">{a.action}</StatusBadge>,
    },
    {
      key: "entity",
      header: "Target",
      render: (a) => `${a.entityType}${a.entityId ? ` #${a.entityId}` : ""}`,
    },
    { key: "details", header: "Details", render: (a) => a.detailsJson ?? "—" },
  ];

  return (
    <WorkspaceLayout title="Admin Overview">
      {loading ? (
        <LoadingState message="Loading platform governance metrics..." />
      ) : error || !overview ? (
        <ErrorState
          message={error ?? "Admin overview unavailable."}
          onRetry={() => void loadAdminData()}
        />
      ) : (
        <div className="form-stack">
          <div className="grid-cards">
            <Card title="Registered Farmers" subtitle="Across all statuses">
              <div className="kpi-header-row">
                <div className="kpi-value-lg">{overview.totalFarmers}</div>
                <div className="service-icon-chip icon-chip-green" style={{ marginBottom: 0 }}>
                  <SupportIcon />
                </div>
              </div>
              <div className="muted" style={{ marginTop: "0.45rem" }}>
                Active: {overview.activeFarmers} • Suspended: {overview.suspendedFarmers} • Pending: {overview.pendingFarmers}
              </div>
            </Card>

            <Card title="Cultivated Crops & Catalog" subtitle="Farmer + reference records">
              <div className="kpi-header-row">
                <div className="kpi-value-lg">{overview.totalCrops}</div>
                <div className="service-icon-chip icon-chip-gold" style={{ marginBottom: 0 }}>
                  <CropIcon />
                </div>
              </div>
              <div className="muted" style={{ marginTop: "0.45rem" }}>
                Catalog: {overview.totalMasterCrops} crops • {overview.totalSoilBenchmarks} soils • {overview.totalDiseasePestEntries} KB entries
              </div>
            </Card>

            <Card title="AI Recommendations" subtitle="Platform-wide advisories">
              <div className="kpi-header-row">
                <div className="kpi-value-lg">{overview.totalRecommendations}</div>
                <div className="service-icon-chip icon-chip-earth" style={{ marginBottom: 0 }}>
                  <AiSparkIcon />
                </div>
              </div>
              <div className="muted" style={{ marginTop: "0.45rem" }}>
                Fallback / rules-based: {overview.fallbackRecommendations}
              </div>
            </Card>
          </div>

          <Card
            title="Governance & Security Audit Logs"
            subtitle="Recent authentication and administrative events"
          >
            <div className="form-stack">
              <DataTable
                caption="System audit logs"
                columns={auditColumns}
                rows={auditPage?.items ?? []}
                rowKey={(a) => a.id}
                emptyTitle="No Audit Events Yet"
                emptyDescription="Account and catalog actions will be logged here."
              />

              {auditPage && auditPage.totalPages > 1 && (
                <div className="row-gap" style={{ justifyContent: "space-between" }}>
                  <span className="muted">
                    Page {auditPage.page + 1} of {auditPage.totalPages}
                  </span>
                  <div className="row-gap">
                    <Button
                      variant="secondary"
                      disabled={auditPage.page === 0}
                      onClick={() => setPage((p) => Math.max(0, p - 1))}
                    >
                      Previous
                    </Button>
                    <Button
                      variant="secondary"
                      disabled={auditPage.page + 1 >= auditPage.totalPages}
                      onClick={() => setPage((p) => p + 1)}
                    >
                      Next
                    </Button>
                  </div>
                </div>
              )}
            </div>
          </Card>
        </div>
      )}
    </WorkspaceLayout>
  );
}

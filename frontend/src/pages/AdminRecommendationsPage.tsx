import { useCallback, useEffect, useState } from "react";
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
  type DataColumn,
} from "../components/ui";
import { WorkspaceLayout } from "../layouts/WorkspaceLayout";
import type { AdminRecommendationAudit } from "../types/admin";
import type { PagedResponse } from "../types/crop";
import type { RecommendationType } from "../types/recommendation";

export function AdminRecommendationsPage() {
  const [recType, setRecType] = useState<RecommendationType | "">("");
  const [fallbackFilter, setFallbackFilter] = useState<"" | "true" | "false">("");
  const [page, setPage] = useState(0);
  const [auditPage, setAuditPage] =
    useState<PagedResponse<AdminRecommendationAudit> | null>(null);
  const [selected, setSelected] = useState<AdminRecommendationAudit | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadAudit = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const fb =
        fallbackFilter === "" ? "" : fallbackFilter === "true";
      setAuditPage(await adminApi.listRecommendations(recType, fb, page, 10));
    } catch (err) {
      setError(
        err instanceof ApiClientError
          ? err.message
          : "Failed to load AI recommendation audit."
      );
    } finally {
      setLoading(false);
    }
  }, [recType, fallbackFilter, page]);

  useEffect(() => {
    void loadAudit();
  }, [loadAudit]);

  const columns: DataColumn<AdminRecommendationAudit>[] = [
    {
      key: "createdAt",
      header: "Timestamp",
      render: (r) => new Date(r.createdAt).toLocaleString(),
    },
    {
      key: "farmer",
      header: "Farmer",
      render: (r) => (
        <div>
          <strong>{r.farmerName}</strong>
          <div className="muted">{r.farmerEmail}</div>
        </div>
      ),
    },
    {
      key: "type",
      header: "Type",
      render: (r) => <StatusBadge tone="primary">{r.recType}</StatusBadge>,
    },
    {
      key: "model",
      header: "Model / Rule",
      render: (r) => (
        <div className="row-gap">
          <span>{r.modelVersion}</span>
          {r.fallback && <StatusBadge tone="warning">FALLBACK</StatusBadge>}
        </div>
      ),
    },
    {
      key: "summary",
      header: "Summary",
      render: (r) => r.summaryText ?? "—",
    },
    {
      key: "inspect",
      header: "Audit",
      render: (r) => (
        <Button variant="secondary" onClick={() => setSelected(r)}>
          Inspect
        </Button>
      ),
    },
  ];

  return (
    <WorkspaceLayout title="AI Recommendation Audit Log">
      <div className="form-stack">
        {selected && (
          <Card
            title={`Audit Entry #${selected.id} — ${selected.farmerName}`}
            subtitle={`${selected.recType} • ${selected.modelVersion} • ${new Date(selected.createdAt).toLocaleString()}`}
            action={
              <Button variant="ghost" onClick={() => setSelected(null)}>
                Close
              </Button>
            }
          >
            <div className="form-stack">
              <div>
                <strong>Input Snapshot JSON:</strong>
                <pre style={{ overflowX: "auto", fontSize: "0.82rem" }}>
                  {selected.inputSnapshotJson}
                </pre>
              </div>
              <div>
                <strong>Output JSON:</strong>
                <pre style={{ overflowX: "auto", fontSize: "0.82rem" }}>
                  {selected.outputJson}
                </pre>
              </div>
              {selected.warningsText && (
                <div className="ui-alert ui-alert-info">
                  <strong>Warnings:</strong> {selected.warningsText}
                </div>
              )}
            </div>
          </Card>
        )}

        <Card title="Platform Recommendation History">
          <div className="form-stack">
            <div className="form-grid">
              <SelectInput
                label="Recommendation Type"
                value={recType}
                options={[
                  { value: "", label: "All Types" },
                  { value: "CROP", label: "Crop" },
                  { value: "FERTILIZER", label: "Fertilizer" },
                  { value: "IRRIGATION", label: "Irrigation" },
                ]}
                onChange={(e) => {
                  setRecType(e.target.value as RecommendationType | "");
                  setPage(0);
                }}
              />
              <SelectInput
                label="Fallback / Rules Filter"
                value={fallbackFilter}
                options={[
                  { value: "", label: "All Engines" },
                  { value: "true", label: "Fallback / Rules Only" },
                  { value: "false", label: "Trained ML Only" },
                ]}
                onChange={(e) => {
                  setFallbackFilter(e.target.value as "" | "true" | "false");
                  setPage(0);
                }}
              />
            </div>

            {loading ? (
              <LoadingState message="Loading AI audit log..." />
            ) : error ? (
              <ErrorState message={error} onRetry={() => void loadAudit()} />
            ) : (
              <>
                <DataTable
                  caption="AI recommendation audit"
                  columns={columns}
                  rows={auditPage?.items ?? []}
                  rowKey={(r) => r.id}
                  emptyTitle="No Recommendations Found"
                  emptyDescription="No recommendations match the current filter."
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
              </>
            )}
          </div>
        </Card>
      </div>
    </WorkspaceLayout>
  );
}

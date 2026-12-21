import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { ApiClientError } from "../api/client";
import { farmerApi } from "../api/farmerApi";
import { reportsApi } from "../api/reportsApi";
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
import type { CropStatus } from "../types/crop";
import type { FarmPlot } from "../types/farmer";
import type {
  CropReportResponse,
  CropReportRow,
  NotificationPageResponse,
} from "../types/reports";

export function FarmerReportsAndNotificationsPage() {
  const { showToast } = useToast();
  const [plots, setPlots] = useState<FarmPlot[]>([]);

  // Notifications state
  const [unreadOnly, setUnreadOnly] = useState(false);
  const [notifPageNum, setNotifPageNum] = useState(0);
  const [notifData, setNotifData] = useState<NotificationPageResponse | null>(
    null
  );
  const [notifLoading, setNotifLoading] = useState(true);
  const [notifError, setNotifError] = useState<string | null>(null);
  const [checkingReminders, setCheckingReminders] = useState(false);

  // Reports state
  const [fromDate, setFromDate] = useState("");
  const [toDate, setToDate] = useState("");
  const [statusFilter, setStatusFilter] = useState<CropStatus | "">("");
  const [plotFilter, setPlotFilter] = useState<number | "">("");
  const [report, setReport] = useState<CropReportResponse | null>(null);
  const [reportLoading, setReportLoading] = useState(true);
  const [reportError, setReportError] = useState<string | null>(null);
  const [exporting, setExporting] = useState(false);

  const loadNotifications = useCallback(async () => {
    setNotifLoading(true);
    setNotifError(null);
    try {
      setNotifData(
        await reportsApi.listNotifications(unreadOnly, notifPageNum, 8)
      );
    } catch (err) {
      setNotifError(
        err instanceof ApiClientError
          ? err.message
          : "Unable to load notifications."
      );
    } finally {
      setNotifLoading(false);
    }
  }, [unreadOnly, notifPageNum]);

  const loadReport = useCallback(async () => {
    setReportLoading(true);
    setReportError(null);
    try {
      setReport(
        await reportsApi.getCropReport({
          fromDate: fromDate || undefined,
          toDate: toDate || undefined,
          status: statusFilter,
          plotId: plotFilter,
        })
      );
    } catch (err) {
      setReportError(
        err instanceof ApiClientError ? err.message : "Unable to load report."
      );
    } finally {
      setReportLoading(false);
    }
  }, [fromDate, toDate, statusFilter, plotFilter]);

  useEffect(() => {
    farmerApi.listPlots().then(setPlots).catch(() => {});
  }, []);

  useEffect(() => {
    void loadNotifications();
  }, [loadNotifications]);

  useEffect(() => {
    void loadReport();
  }, [loadReport]);

  const handleCheckReminders = async () => {
    setCheckingReminders(true);
    try {
      const res = await reportsApi.checkReminders();
      showToast({
        variant: "info",
        title: "Reminders checked",
        message: `${res.createdReminders} new due reminder(s) generated.`,
      });
      await loadNotifications();
    } catch (err) {
      showToast({
        variant: "error",
        title: "Check failed",
        message: err instanceof ApiClientError ? err.message : "Failed.",
      });
    } finally {
      setCheckingReminders(false);
    }
  };

  const handleMarkRead = async (id: number) => {
    try {
      await reportsApi.markRead(id);
      await loadNotifications();
    } catch (err) {
      showToast({
        variant: "error",
        title: "Action failed",
        message: err instanceof ApiClientError ? err.message : "Failed.",
      });
    }
  };

  const handleMarkAllRead = async () => {
    try {
      const res = await reportsApi.markAllRead();
      showToast({
        variant: "success",
        title: "Marked read",
        message: `${res.markedReadCount} notification(s) marked read.`,
      });
      await loadNotifications();
    } catch (err) {
      showToast({
        variant: "error",
        title: "Action failed",
        message: err instanceof ApiClientError ? err.message : "Failed.",
      });
    }
  };

  const handleDownloadCsv = async () => {
    setExporting(true);
    try {
      await reportsApi.downloadCropCsv({
        fromDate: fromDate || undefined,
        toDate: toDate || undefined,
        status: statusFilter,
        plotId: plotFilter,
      });
      showToast({ variant: "success", title: "CSV report downloaded" });
    } catch (err) {
      showToast({
        variant: "error",
        title: "Export failed",
        message: err instanceof ApiClientError ? err.message : "Export failed.",
      });
    } finally {
      setExporting(false);
    }
  };

  const reportColumns: DataColumn<CropReportRow>[] = [
    {
      key: "crop",
      header: "Crop",
      render: (r) => (
        <div>
          <Link to={`/farmer/crops/${r.cropId}`}>
            <strong>{r.cropName}</strong>
          </Link>
          {r.variety && <div className="muted">{r.variety}</div>}
        </div>
      ),
    },
    { key: "plot", header: "Plot", render: (r) => r.plotName },
    {
      key: "area",
      header: "Area",
      render: (r) => `${r.plantedAreaValue} ${r.plantedAreaUnit}`,
    },
    { key: "planted", header: "Planted", render: (r) => r.plantingDate },
    {
      key: "status",
      header: "Status",
      render: (r) => <StatusBadge tone="primary">{r.status}</StatusBadge>,
    },
    {
      key: "resources",
      header: "Inputs & Logs",
      render: (r) =>
        `Fert: ${r.fertilizerApplicationsCount} (${r.totalFertilizerQuantity}) • Irrig: ${r.completedIrrigationsCount}/${r.irrigationSchedulesCount} • Mon: ${r.monitoringLogsCount}`,
    },
  ];

  return (
    <WorkspaceLayout title="Reports & Notifications">
      <div className="form-stack">
        <Card
          title="In-App Notifications & Farming Reminders"
          subtitle="Scheduled UTC reminders for irrigation, fertilizer checks, pest inspections, harvest windows, and weather alerts. (External push notifications are not configured.)"
          action={
            <div className="row-gap">
              <StatusBadge tone="primary">
                Unread: {notifData?.unreadCount ?? 0}
              </StatusBadge>
              <Button
                variant="secondary"
                loading={checkingReminders}
                onClick={() => void handleCheckReminders()}
              >
                Check Due Reminders
              </Button>
              <Button
                variant="ghost"
                disabled={(notifData?.unreadCount ?? 0) === 0}
                onClick={() => void handleMarkAllRead()}
              >
                Mark All Read
              </Button>
            </div>
          }
        >
          <div className="form-stack">
            <div className="row-gap">
              <Button
                variant={!unreadOnly ? "primary" : "secondary"}
                onClick={() => {
                  setUnreadOnly(false);
                  setNotifPageNum(0);
                }}
              >
                All Notifications
              </Button>
              <Button
                variant={unreadOnly ? "primary" : "secondary"}
                onClick={() => {
                  setUnreadOnly(true);
                  setNotifPageNum(0);
                }}
              >
                Unread Only
              </Button>
            </div>

            {notifLoading ? (
              <LoadingState message="Loading notifications..." />
            ) : notifError ? (
              <ErrorState
                message={notifError}
                onRetry={() => void loadNotifications()}
              />
            ) : (notifData?.page.items.length ?? 0) === 0 ? (
              <EmptyState
                title="No Notifications"
                description="Scheduled reminders and weather alerts will appear here."
              />
            ) : (
              <div className="form-stack">
                {notifData!.page.items.map((n) => (
                  <div
                    key={n.id}
                    className="ui-card"
                    style={{
                      padding: "1rem",
                      opacity: n.read ? 0.78 : 1,
                    }}
                  >
                    <div className="ui-card-header">
                      <div>
                        <strong>{n.title}</strong>
                        <div className="muted" style={{ fontSize: "0.82rem" }}>
                          {new Date(n.createdAt).toLocaleString()}
                        </div>
                      </div>
                      <div className="row-gap">
                        {n.demo && <StatusBadge tone="warning">DEMO</StatusBadge>}
                        <StatusBadge
                          tone={
                            n.category === "WEATHER_ALERT"
                              ? "warning"
                              : "primary"
                          }
                        >
                          {n.category}
                        </StatusBadge>
                        {!n.read ? (
                          <Button
                            variant="secondary"
                            onClick={() => void handleMarkRead(n.id)}
                          >
                            Mark Read
                          </Button>
                        ) : (
                          <StatusBadge tone="success">READ</StatusBadge>
                        )}
                      </div>
                    </div>
                    <p style={{ margin: 0 }}>{n.message}</p>
                  </div>
                ))}

                {notifData!.page.totalPages > 1 && (
                  <div className="row-gap" style={{ justifyContent: "space-between" }}>
                    <span className="muted">
                      Page {notifData!.page.page + 1} of{" "}
                      {notifData!.page.totalPages}
                    </span>
                    <div className="row-gap">
                      <Button
                        variant="secondary"
                        disabled={notifData!.page.page === 0}
                        onClick={() => setNotifPageNum((p) => Math.max(0, p - 1))}
                      >
                        Previous
                      </Button>
                      <Button
                        variant="secondary"
                        disabled={
                          notifData!.page.page + 1 >= notifData!.page.totalPages
                        }
                        onClick={() => setNotifPageNum((p) => p + 1)}
                      >
                        Next
                      </Button>
                    </div>
                  </div>
                )}
              </div>
            )}
          </div>
        </Card>

        <Card
          title="Crop Performance & Resource Reports"
          subtitle="Filter by planting date, plot, or status and export matching rows as CSV or print as PDF."
          action={
            <div className="row-gap">
              <Button
                variant="primary"
                loading={exporting}
                onClick={() => void handleDownloadCsv()}
              >
                Export CSV
              </Button>
              <Button variant="secondary" onClick={() => window.print()}>
                Print / Save PDF
              </Button>
              <Link
                to="/farmer/recommendations"
                className="ui-btn ui-btn-ghost"
              >
                AI History
              </Link>
            </div>
          }
        >
          <div className="form-stack">
            <div className="form-grid">
              <TextInput
                label="Planting From"
                type="date"
                value={fromDate}
                onChange={(e) => setFromDate(e.target.value)}
              />
              <TextInput
                label="Planting To"
                type="date"
                value={toDate}
                onChange={(e) => setToDate(e.target.value)}
              />
              <SelectInput
                label="Status"
                value={statusFilter}
                options={[
                  { value: "", label: "All Statuses" },
                  { value: "PLANNED", label: "Planned" },
                  { value: "ACTIVE", label: "Active" },
                  { value: "HARVESTED", label: "Harvested" },
                  { value: "FAILED", label: "Failed" },
                  { value: "CANCELLED", label: "Cancelled" },
                ]}
                onChange={(e) =>
                  setStatusFilter(e.target.value as CropStatus | "")
                }
              />
              <SelectInput
                label="Plot"
                value={plotFilter === "" ? "" : String(plotFilter)}
                options={[
                  { value: "", label: "All Plots" },
                  ...plots.map((p) => ({
                    value: String(p.id),
                    label: p.plotName,
                  })),
                ]}
                onChange={(e) =>
                  setPlotFilter(e.target.value ? Number(e.target.value) : "")
                }
              />
            </div>

            {reportLoading ? (
              <LoadingState message="Building crop report..." />
            ) : reportError || !report ? (
              <ErrorState
                message={reportError ?? "Report unavailable."}
                onRetry={() => void loadReport()}
              />
            ) : (
              <>
                <div className="grid-cards">
                  <div>
                    <strong>Matching Crops:</strong> {report.totalCrops} (Active:{" "}
                    {report.activeCrops}, Harvested: {report.harvestedCrops})
                  </div>
                  <div>
                    <strong>Fertilizer Logs:</strong>{" "}
                    {report.totalFertilizerApplications}
                  </div>
                  <div>
                    <strong>Irrigations / Monitoring:</strong>{" "}
                    {report.totalIrrigationSchedules} /{" "}
                    {report.totalMonitoringLogs}
                  </div>
                </div>

                <DataTable
                  caption="Filtered crop lifecycle report"
                  columns={reportColumns}
                  rows={report.rows}
                  rowKey={(r) => r.cropId}
                  emptyTitle="No Crops Match Report Filters"
                  emptyDescription="Adjust date, plot, or status filters above."
                />
              </>
            )}
          </div>
        </Card>
      </div>
    </WorkspaceLayout>
  );
}

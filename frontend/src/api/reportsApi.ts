import { apiFetchRaw, apiRequest } from "./client";
import type { CropStatus } from "../types/crop";
import type {
  CropReportResponse,
  NotificationItem,
  NotificationPageResponse,
} from "../types/reports";

export interface CropReportFilters {
  fromDate?: string;
  toDate?: string;
  status?: CropStatus | "";
  plotId?: number | "";
}

function buildReportQuery(filters: CropReportFilters): string {
  const query = new URLSearchParams();
  if (filters.fromDate) query.set("fromDate", filters.fromDate);
  if (filters.toDate) query.set("toDate", filters.toDate);
  if (filters.status) query.set("status", filters.status);
  if (filters.plotId !== "" && filters.plotId !== undefined) {
    query.set("plotId", String(filters.plotId));
  }
  return query.toString();
}

export const reportsApi = {
  getCropReport: (filters: CropReportFilters) => {
    const qs = buildReportQuery(filters);
    return apiRequest<CropReportResponse>(`/reports/crops${qs ? `?${qs}` : ""}`);
  },

  downloadCropCsv: async (filters: CropReportFilters): Promise<void> => {
    const qs = buildReportQuery(filters);
    const res = await apiFetchRaw(
      `/reports/crops/export?format=csv${qs ? `&${qs}` : ""}`
    );
    const blob = await res.blob();
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = "crop-report.csv";
    document.body.appendChild(link);
    link.click();
    link.remove();
    URL.revokeObjectURL(url);
  },

  listNotifications: (unreadOnly = false, page = 0, size = 10) =>
    apiRequest<NotificationPageResponse>(
      `/notifications?unreadOnly=${unreadOnly}&page=${page}&size=${size}`
    ),

  checkReminders: () =>
    apiRequest<{ createdReminders: number }>("/notifications/check-reminders", {
      method: "POST",
    }),

  markRead: (id: number) =>
    apiRequest<NotificationItem>(`/notifications/${id}/read`, {
      method: "PATCH",
    }),

  markAllRead: () =>
    apiRequest<{ markedReadCount: number }>("/notifications/read-all", {
      method: "PATCH",
    }),
};

import { apiRequest } from "./client";
import type {
  AccountStatus,
  AdminAuditLog,
  AdminDiseasePest,
  AdminDiseasePestPayload,
  AdminFarmerSummary,
  AdminMasterCrop,
  AdminMasterCropPayload,
  AdminOverview,
  AdminRecommendationAudit,
  AdminUpdateFarmerPayload,
} from "../types/admin";
import type { PagedResponse } from "../types/crop";
import type { RecommendationType } from "../types/recommendation";

export const adminApi = {
  getOverview: () => apiRequest<AdminOverview>("/admin/overview"),

  listFarmers: (search = "", status: AccountStatus | "" = "", page = 0, size = 10) => {
    const query = new URLSearchParams();
    if (search.trim()) query.set("search", search.trim());
    if (status) query.set("status", status);
    query.set("page", String(page));
    query.set("size", String(size));
    return apiRequest<PagedResponse<AdminFarmerSummary>>(`/admin/farmers?${query.toString()}`);
  },

  updateFarmer: (userId: number, payload: AdminUpdateFarmerPayload) =>
    apiRequest<AdminFarmerSummary>(`/admin/farmers/${userId}`, {
      method: "PUT",
      body: JSON.stringify(payload),
    }),

  updateFarmerStatus: (
    userId: number,
    status: AccountStatus,
    emailVerified?: boolean
  ) =>
    apiRequest<AdminFarmerSummary>(`/admin/farmers/${userId}/status`, {
      method: "PATCH",
      body: JSON.stringify({ status, emailVerified }),
    }),

  deleteFarmer: (userId: number) =>
    apiRequest<void>(`/admin/farmers/${userId}`, { method: "DELETE" }),

  listMasterCrops: () => apiRequest<AdminMasterCrop[]>("/admin/master-crops"),

  createMasterCrop: (payload: AdminMasterCropPayload) =>
    apiRequest<AdminMasterCrop>("/admin/master-crops", {
      method: "POST",
      body: JSON.stringify(payload),
    }),

  updateMasterCrop: (id: number, payload: AdminMasterCropPayload) =>
    apiRequest<AdminMasterCrop>(`/admin/master-crops/${id}`, {
      method: "PUT",
      body: JSON.stringify(payload),
    }),

  listDiseasesPests: () => apiRequest<AdminDiseasePest[]>("/admin/diseases-pests"),

  createDiseasePest: (payload: AdminDiseasePestPayload) =>
    apiRequest<AdminDiseasePest>("/admin/diseases-pests", {
      method: "POST",
      body: JSON.stringify(payload),
    }),

  updateDiseasePest: (id: number, payload: AdminDiseasePestPayload) =>
    apiRequest<AdminDiseasePest>(`/admin/diseases-pests/${id}`, {
      method: "PUT",
      body: JSON.stringify(payload),
    }),

  listRecommendations: (
    recType: RecommendationType | "" = "",
    fallbackOnly: boolean | "" = "",
    page = 0,
    size = 10
  ) => {
    const query = new URLSearchParams();
    if (recType) query.set("recType", recType);
    if (fallbackOnly !== "") query.set("fallbackOnly", String(fallbackOnly));
    query.set("page", String(page));
    query.set("size", String(size));
    return apiRequest<PagedResponse<AdminRecommendationAudit>>(
      `/admin/recommendations?${query.toString()}`
    );
  },

  listAuditLogs: (page = 0, size = 10) =>
    apiRequest<PagedResponse<AdminAuditLog>>(
      `/admin/audit-logs?page=${page}&size=${size}`
    ),
};

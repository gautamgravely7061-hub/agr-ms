import { apiFetchRaw, apiRequest } from "./client";
import type {
  CropImageItem,
  DiseasePestEntryType,
  DiseasePestReference,
  MonitoringLog,
  MonitoringLogPayload,
} from "../types/monitoring";

export const monitoringApi = {
  listLogs: (cropId: number) =>
    apiRequest<MonitoringLog[]>(`/crops/${cropId}/monitoring`),

  addLog: (cropId: number, payload: MonitoringLogPayload) =>
    apiRequest<MonitoringLog>(`/crops/${cropId}/monitoring`, {
      method: "POST",
      body: JSON.stringify(payload),
    }),

  deleteLog: (cropId: number, logId: number) =>
    apiRequest<void>(`/crops/${cropId}/monitoring/${logId}`, {
      method: "DELETE",
    }),

  uploadImage: (logId: number, file: File, caption?: string) => {
    const formData = new FormData();
    formData.append("file", file);
    if (caption?.trim()) {
      formData.append("caption", caption.trim());
    }
    return apiRequest<CropImageItem>(`/monitoring/${logId}/images`, {
      method: "POST",
      body: formData,
    });
  },

  deleteImage: (imageId: number) =>
    apiRequest<void>(`/images/${imageId}`, {
      method: "DELETE",
    }),

  fetchAuthorizedImageBlob: async (imageId: number): Promise<Blob> => {
    const res = await apiFetchRaw(`/images/${imageId}`);
    return res.blob();
  },

  searchDiseasesPests: (entryType?: DiseasePestEntryType | "", search?: string) => {
    const query = new URLSearchParams();
    if (entryType) query.set("entryType", entryType);
    if (search?.trim()) query.set("search", search.trim());
    const qs = query.toString();
    return apiRequest<DiseasePestReference[]>(
      `/reference/diseases-pests${qs ? `?${qs}` : ""}`
    );
  },
};

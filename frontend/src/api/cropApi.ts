import { apiRequest } from "./client";
import type {
  CropDetail,
  CropPayload,
  CropStatus,
  CropSummary,
  FarmerIrrigationSchedule,
  FertilizerLog,
  FertilizerLogPayload,
  IrrigationSchedule,
  IrrigationSchedulePayload,
  IrrigationStatus,
  MasterCropOption,
  PagedResponse,
} from "../types/crop";

export interface CropListParams {
  search?: string;
  status?: CropStatus | "";
  plotId?: number | "";
  page?: number;
  size?: number;
}

export const cropApi = {
  listMasterCrops: () => apiRequest<MasterCropOption[]>("/reference/master-crops"),

  listCrops: (params: CropListParams) => {
    const query = new URLSearchParams();
    if (params.search?.trim()) query.set("search", params.search.trim());
    if (params.status) query.set("status", params.status);
    if (params.plotId !== "" && params.plotId !== undefined) {
      query.set("plotId", String(params.plotId));
    }
    query.set("page", String(params.page ?? 0));
    query.set("size", String(params.size ?? 8));
    return apiRequest<PagedResponse<CropSummary>>(`/crops?${query.toString()}`);
  },

  getCropDetail: (cropId: number) => apiRequest<CropDetail>(`/crops/${cropId}`),

  createCrop: (payload: CropPayload) =>
    apiRequest<CropSummary>("/crops", {
      method: "POST",
      body: JSON.stringify(payload),
    }),

  updateCrop: (cropId: number, payload: CropPayload) =>
    apiRequest<CropSummary>(`/crops/${cropId}`, {
      method: "PUT",
      body: JSON.stringify(payload),
    }),

  deleteCrop: (cropId: number) =>
    apiRequest<void>(`/crops/${cropId}`, {
      method: "DELETE",
    }),

  addFertilizerLog: (cropId: number, payload: FertilizerLogPayload) =>
    apiRequest<FertilizerLog>(`/crops/${cropId}/fertilizers`, {
      method: "POST",
      body: JSON.stringify(payload),
    }),

  deleteFertilizerLog: (cropId: number, logId: number) =>
    apiRequest<void>(`/crops/${cropId}/fertilizers/${logId}`, {
      method: "DELETE",
    }),

  addIrrigationSchedule: (cropId: number, payload: IrrigationSchedulePayload) =>
    apiRequest<IrrigationSchedule>(`/crops/${cropId}/irrigations`, {
      method: "POST",
      body: JSON.stringify(payload),
    }),

  listAllIrrigations: () =>
    apiRequest<FarmerIrrigationSchedule[]>("/crops/irrigations"),

  updateIrrigationStatus: (
    cropId: number,
    scheduleId: number,
    status: IrrigationStatus
  ) =>
    apiRequest<IrrigationSchedule>(`/crops/${cropId}/irrigations/${scheduleId}`, {
      method: "PATCH",
      body: JSON.stringify({ status }),
    }),

  deleteIrrigationSchedule: (cropId: number, scheduleId: number) =>
    apiRequest<void>(`/crops/${cropId}/irrigations/${scheduleId}`, {
      method: "DELETE",
    }),
};

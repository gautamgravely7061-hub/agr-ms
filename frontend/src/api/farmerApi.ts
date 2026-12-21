import { apiRequest } from "./client";
import type {
  FarmPlot,
  FarmPlotPayload,
  FarmerDashboardResponse,
} from "../types/farmer";

export const farmerApi = {
  getDashboard: () =>
    apiRequest<FarmerDashboardResponse>("/farmer/dashboard"),

  listPlots: () => apiRequest<FarmPlot[]>("/plots"),

  createPlot: (payload: FarmPlotPayload) =>
    apiRequest<FarmPlot>("/plots", {
      method: "POST",
      body: JSON.stringify(payload),
    }),

  updatePlot: (plotId: number, payload: FarmPlotPayload) =>
    apiRequest<FarmPlot>(`/plots/${plotId}`, {
      method: "PUT",
      body: JSON.stringify(payload),
    }),

  deletePlot: (plotId: number) =>
    apiRequest<void>(`/plots/${plotId}`, {
      method: "DELETE",
    }),
};

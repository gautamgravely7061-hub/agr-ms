import { apiRequest } from "./client";
import type {
  PlotSoilOverview,
  SoilBenchmark,
  SoilBenchmarkPayload,
  SoilProfile,
  SoilProfilePayload,
  SoilReading,
  SoilReadingPayload,
} from "../types/soil";

export const soilApi = {
  listBenchmarks: () => apiRequest<SoilBenchmark[]>("/reference/soil-benchmarks"),

  getPlotSoil: (plotId: number) =>
    apiRequest<PlotSoilOverview>(`/plots/${plotId}/soil`),

  upsertSoilProfile: (plotId: number, payload: SoilProfilePayload) =>
    apiRequest<SoilProfile>(`/plots/${plotId}/soil-profile`, {
      method: "PUT",
      body: JSON.stringify(payload),
    }),

  addSoilReading: (plotId: number, payload: SoilReadingPayload) =>
    apiRequest<SoilReading>(`/plots/${plotId}/soil-readings`, {
      method: "POST",
      body: JSON.stringify(payload),
    }),

  deleteSoilReading: (plotId: number, readingId: number) =>
    apiRequest<void>(`/plots/${plotId}/soil-readings/${readingId}`, {
      method: "DELETE",
    }),

  adminListBenchmarks: () =>
    apiRequest<SoilBenchmark[]>("/admin/soil-benchmarks"),

  adminCreateBenchmark: (payload: SoilBenchmarkPayload) =>
    apiRequest<SoilBenchmark>("/admin/soil-benchmarks", {
      method: "POST",
      body: JSON.stringify(payload),
    }),

  adminUpdateBenchmark: (id: number, payload: SoilBenchmarkPayload) =>
    apiRequest<SoilBenchmark>(`/admin/soil-benchmarks/${id}`, {
      method: "PUT",
      body: JSON.stringify(payload),
    }),
};

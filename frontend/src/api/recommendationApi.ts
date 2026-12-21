import { apiRequest } from "./client";
import type { PagedResponse } from "../types/crop";
import type {
  CropRecommendationPayload,
  FertilizerRecommendationPayload,
  IrrigationRecommendationPayload,
  RecommendationItem,
  RecommendationType,
} from "../types/recommendation";

export const recommendationApi = {
  recommendCrop: (payload: CropRecommendationPayload) =>
    apiRequest<RecommendationItem>("/recommendations/crop", {
      method: "POST",
      body: JSON.stringify(payload),
    }),

  recommendFertilizer: (payload: FertilizerRecommendationPayload) =>
    apiRequest<RecommendationItem>("/recommendations/fertilizer", {
      method: "POST",
      body: JSON.stringify(payload),
    }),

  recommendIrrigation: (payload: IrrigationRecommendationPayload) =>
    apiRequest<RecommendationItem>("/recommendations/irrigation", {
      method: "POST",
      body: JSON.stringify(payload),
    }),

  listHistory: (recType?: RecommendationType | "", page = 0, size = 8) => {
    const query = new URLSearchParams();
    if (recType) query.set("recType", recType);
    query.set("page", String(page));
    query.set("size", String(size));
    return apiRequest<PagedResponse<RecommendationItem>>(
      `/recommendations/history?${query.toString()}`
    );
  },
};

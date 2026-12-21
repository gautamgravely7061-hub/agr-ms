import { apiRequest } from "./client";
import type { WeatherAlertItem, WeatherOverviewResponse } from "../types/weather";

export const weatherApi = {
  getOverview: (plotId?: number | null, refresh = false) => {
    const query = new URLSearchParams();
    if (plotId != null) query.set("plotId", String(plotId));
    if (refresh) query.set("refresh", "true");
    const qs = query.toString();
    return apiRequest<WeatherOverviewResponse>(
      `/weather/overview${qs ? `?${qs}` : ""}`
    );
  },

  acknowledgeAlert: (alertId: number) =>
    apiRequest<WeatherAlertItem>(`/weather/alerts/${alertId}/acknowledge`, {
      method: "PATCH",
    }),
};

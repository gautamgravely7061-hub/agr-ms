import type { CropStatus, PagedResponse } from "./crop";
import type { AreaUnit } from "./farmer";

export type NotificationCategory =
  | "WEATHER_ALERT"
  | "IRRIGATION_REMINDER"
  | "FERTILIZER_REMINDER"
  | "PEST_CHECK"
  | "HARVEST_WINDOW"
  | "SYSTEM";

export interface NotificationItem {
  id: number;
  category: NotificationCategory;
  title: string;
  message: string;
  read: boolean;
  demo: boolean;
  scheduledFor: string | null;
  readAt: string | null;
  createdAt: string;
}

export interface NotificationPageResponse {
  unreadCount: number;
  page: PagedResponse<NotificationItem>;
}

export interface CropReportRow {
  cropId: number;
  cropName: string;
  variety: string | null;
  plotName: string;
  plantedAreaValue: number;
  plantedAreaUnit: AreaUnit;
  plantingDate: string;
  expectedHarvestDate: string | null;
  actualHarvestDate: string | null;
  status: CropStatus;
  growthStage: string | null;
  fertilizerApplicationsCount: number;
  totalFertilizerQuantity: number;
  irrigationSchedulesCount: number;
  completedIrrigationsCount: number;
  monitoringLogsCount: number;
  diseaseOrPestObservationsCount: number;
}

export interface CropReportResponse {
  totalCrops: number;
  activeCrops: number;
  harvestedCrops: number;
  totalFertilizerApplications: number;
  totalIrrigationSchedules: number;
  totalMonitoringLogs: number;
  rows: CropReportRow[];
}

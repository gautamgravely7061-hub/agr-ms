import type { AreaUnit } from "./farmer";

export type CropStatus =
  | "PLANNED"
  | "ACTIVE"
  | "HARVESTED"
  | "FAILED"
  | "CANCELLED";

export type IrrigationStatus =
  | "SCHEDULED"
  | "COMPLETED"
  | "SKIPPED"
  | "CANCELLED";

export interface PagedResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface MasterCropOption {
  id: number;
  cropName: string;
  category: string | null;
  typicalSeason: string | null;
  typicalDurationDays: number | null;
}

export interface CropSummary {
  id: number;
  plotId: number;
  plotName: string;
  masterCropId: number | null;
  cropName: string;
  variety: string | null;
  plantedAreaValue: number;
  plantedAreaUnit: AreaUnit;
  plantingDate: string;
  expectedHarvestDate: string | null;
  actualHarvestDate: string | null;
  status: CropStatus;
  growthStage: string | null;
  updatedAt: string;
}

export interface CropPayload {
  plotId: number;
  masterCropId?: number | null;
  cropName: string;
  variety?: string | null;
  plantedAreaValue: number;
  plantedAreaUnit: AreaUnit;
  plantingDate: string;
  expectedHarvestDate?: string | null;
  actualHarvestDate?: string | null;
  status: CropStatus;
  growthStage?: string | null;
  notes?: string | null;
}

export interface FertilizerLog {
  id: number;
  cropId: number;
  fertilizerName: string;
  npkRatio: string | null;
  quantityValue: number;
  quantityUnit: string;
  applicationMethod: string | null;
  appliedAt: string;
  notes: string | null;
  createdAt: string;
}

export interface FertilizerLogPayload {
  fertilizerName: string;
  npkRatio?: string | null;
  quantityValue: number;
  quantityUnit: string;
  applicationMethod?: string | null;
  appliedAt: string;
  notes?: string | null;
}

export interface IrrigationSchedule {
  id: number;
  cropId: number;
  scheduledDate: string;
  scheduledTime: string | null;
  waterAmountLiters: number | null;
  irrigationMethod: string | null;
  status: IrrigationStatus;
  completedAt: string | null;
  notes: string | null;
  createdAt: string;
}

export interface FarmerIrrigationSchedule extends IrrigationSchedule {
  cropName: string;
  plotId: number;
  plotName: string;
}

export interface IrrigationSchedulePayload {
  scheduledDate: string;
  scheduledTime?: string | null;
  waterAmountLiters?: number | null;
  irrigationMethod?: string | null;
  status?: IrrigationStatus;
  notes?: string | null;
}

export interface TimelineEvent {
  eventDate: string;
  eventType: string;
  title: string;
  detail: string;
}

export interface CropDetail {
  id: number;
  plotId: number;
  plotName: string;
  masterCropId: number | null;
  cropName: string;
  variety: string | null;
  plantedAreaValue: number;
  plantedAreaUnit: AreaUnit;
  plantingDate: string;
  expectedHarvestDate: string | null;
  actualHarvestDate: string | null;
  status: CropStatus;
  growthStage: string | null;
  notes: string | null;
  createdAt: string;
  updatedAt: string;
  fertilizerLogs: FertilizerLog[];
  irrigationSchedules: IrrigationSchedule[];
  timeline: TimelineEvent[];
}

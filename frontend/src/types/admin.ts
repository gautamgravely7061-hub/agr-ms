import type { RecommendationType } from "./recommendation";

export type AccountStatus = "PENDING" | "ACTIVE" | "SUSPENDED";
export type DiseasePestEntryType = "DISEASE" | "PEST";

export interface AdminOverview {
  totalFarmers: number;
  activeFarmers: number;
  suspendedFarmers: number;
  pendingFarmers: number;
  totalCrops: number;
  totalMasterCrops: number;
  totalSoilBenchmarks: number;
  totalDiseasePestEntries: number;
  totalRecommendations: number;
  fallbackRecommendations: number;
}

export interface AdminFarmerSummary {
  userId: number;
  farmerProfileId: number;
  email: string;
  fullName: string;
  phone: string | null;
  district: string | null;
  state: string | null;
  country: string | null;
  status: AccountStatus;
  emailVerified: boolean;
  lastLoginAt: string | null;
  createdAt: string;
  totalPlots: number;
  totalCrops: number;
  activeCrops: number;
  totalRecommendations: number;
}

export interface AdminUpdateFarmerPayload {
  fullName: string;
  phone?: string | null;
  district?: string | null;
  state?: string | null;
  country?: string | null;
  status: AccountStatus;
  emailVerified: boolean;
}

export interface AdminMasterCrop {
  id: number;
  cropName: string;
  scientificName: string | null;
  category: string | null;
  typicalSeason: string | null;
  idealPhMin: number | null;
  idealPhMax: number | null;
  idealTempMinC: number | null;
  idealTempMaxC: number | null;
  waterRequirement: string | null;
  typicalDurationDays: number | null;
  cultivationGuidelines: string | null;
  active: boolean;
}

export interface AdminMasterCropPayload {
  cropName: string;
  scientificName?: string | null;
  category?: string | null;
  typicalSeason?: string | null;
  idealPhMin?: number | null;
  idealPhMax?: number | null;
  idealTempMinC?: number | null;
  idealTempMaxC?: number | null;
  waterRequirement?: string | null;
  typicalDurationDays?: number | null;
  cultivationGuidelines?: string | null;
  active?: boolean;
}

export interface AdminDiseasePest {
  id: number;
  entryType: DiseasePestEntryType;
  name: string;
  affectedCrops: string | null;
  symptoms: string | null;
  preventiveMeasures: string | null;
  correctiveMeasures: string | null;
  severityLevel: string | null;
  active: boolean;
}

export interface AdminDiseasePestPayload {
  entryType: DiseasePestEntryType;
  name: string;
  affectedCrops?: string | null;
  symptoms?: string | null;
  preventiveMeasures?: string | null;
  correctiveMeasures?: string | null;
  severityLevel?: string | null;
  active?: boolean;
}

export interface AdminRecommendationAudit {
  id: number;
  farmerId: number;
  farmerName: string;
  farmerEmail: string;
  recType: RecommendationType;
  plotName: string | null;
  cropName: string | null;
  summaryText: string | null;
  modelVersion: string;
  fallback: boolean;
  inputSnapshotJson: string;
  outputJson: string;
  warningsText: string | null;
  createdAt: string;
}

export interface AdminAuditLog {
  id: number;
  actorUserId: number | null;
  actorEmail: string;
  action: string;
  entityType: string;
  entityId: string | null;
  detailsJson: string | null;
  createdAt: string;
}

import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { ApiClientError } from "../api/client";
import { farmerApi } from "../api/farmerApi";
import {
  AiSparkIcon,
  AlertBellIcon,
  Card,
  CropIcon,
  DataTable,
  EmptyState,
  ErrorState,
  LoadingState,
  SoilIcon,
  StatusBadge,
  SupportIcon,
  WeatherIcon,
  type DataColumn,
} from "../components/ui";
import { WorkspaceLayout } from "../layouts/WorkspaceLayout";
import type {
  FarmerDashboardResponse,
  RecentCropSummary,
} from "../types/farmer";

function formatMetric(value: number | null, suffix = ""): string {
  return value !== null ? `${value}${suffix}` : "Not measured";
}

const QUICK_MODULE_CARDS = [
  {
    title: "My Farm Plots",
    description: "Create, update, and map your agricultural plots with area & irrigation source.",
    to: "/farmer/plots",
    toneClass: "icon-chip-green",
    icon: <SoilIcon width={24} height={24} />,
  },
  {
    title: "Crop Management",
    description: "Register plots, track sowing & harvest dates, fertilizers, and crop timelines.",
    to: "/farmer/crops",
    toneClass: "icon-chip-green",
    icon: <CropIcon width={24} height={24} />,
  },
  {
    title: "Smart Crop Advisor",
    description: "Enter soil NPK, pH, season & weather for ML-based crop predictions.",
    to: "/farmer/recommendations?mode=CROP",
    toneClass: "icon-chip-gold",
    icon: <AiSparkIcon width={24} height={24} />,
  },
  {
    title: "Soil Health",
    description: "Log NPK, pH, and soil moisture tests with nutrient benchmark tracking.",
    to: "/farmer/soil",
    toneClass: "icon-chip-earth",
    icon: <SoilIcon width={24} height={24} />,
  },
  {
    title: "Weather Information",
    description: "7-day forecasts, heavy rain warnings, and dry-spell field alerts.",
    to: "/farmer/weather",
    toneClass: "icon-chip-gold",
    icon: <WeatherIcon width={24} height={24} />,
  },
  {
    title: "Fertilizer Guidance",
    description: "Get NPK nutrient-gap recommendations matched to crop stage and soil test.",
    to: "/farmer/recommendations?mode=FERTILIZER",
    toneClass: "icon-chip-earth",
    icon: <CropIcon width={24} height={24} />,
  },
  {
    title: "Irrigation Management",
    description: "Schedule crop watering cycles, track liters applied, and check rain holds.",
    to: "/farmer/irrigation",
    toneClass: "icon-chip-green",
    icon: <WeatherIcon width={24} height={24} />,
  },
  {
    title: "Government Schemes",
    description: "Explore PM-KISAN, PMFBY, Soil Health Card, KCC, and mandi prices.",
    to: "/farmer-support?section=schemes",
    toneClass: "icon-chip-gold",
    icon: <SupportIcon width={24} height={24} />,
  },
];

export function FarmerDashboardPage() {
  const [data, setData] = useState<FarmerDashboardResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadDashboard = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await farmerApi.getDashboard();
      setData(res);
    } catch (err) {
      setError(
        err instanceof ApiClientError
          ? err.message
          : "Unable to load farmer dashboard."
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadDashboard();
  }, [loadDashboard]);

  const cropColumns: DataColumn<RecentCropSummary>[] = [
    {
      key: "cropName",
      header: "Crop",
      render: (c) => (
        <div>
          <Link to={`/farmer/crops/${c.id}`}>
            <strong>{c.cropName}</strong>
          </Link>
          {c.variety && <div className="muted">{c.variety}</div>}
        </div>
      ),
    },
    { key: "plotName", header: "Plot", render: (c) => c.plotName },
    {
      key: "status",
      header: "Status",
      render: (c) => (
        <StatusBadge tone={c.status === "ACTIVE" ? "success" : "neutral"}>
          {c.status}
        </StatusBadge>
      ),
    },
    { key: "plantingDate", header: "Planted", render: (c) => c.plantingDate },
  ];

  return (
    <WorkspaceLayout title="Farmer Dashboard">
      {loading ? (
        <LoadingState message="Loading farm metrics from database..." />
      ) : error || !data ? (
        <ErrorState
          message={error ?? "Dashboard data unavailable."}
          onRetry={() => void loadDashboard()}
        />
      ) : (
        <div className="form-stack" style={{ gap: "1.25rem" }}>
          {!data.locationConfigured && (
            <div className="ui-alert ui-alert-info">
              Farm latitude and longitude are not set yet.{" "}
              <Link to="/farmer/profile">Complete your farm location</Link> so
              local weather forecasts can match your farm.
            </div>
          )}

          <div className="grid-cards">
            <Card
              title="Total Crops & Plots"
              subtitle="All recorded crop cycles"
              action={
                <Link to="/farmer/plots" className="ui-btn ui-btn-secondary">
                  Manage Plots
                </Link>
              }
            >
              <div className="kpi-header-row">
                <div className="kpi-value-lg">{data.totalCrops}</div>
                <div className="service-icon-chip icon-chip-green" style={{ marginBottom: 0 }}>
                  <CropIcon />
                </div>
              </div>
              <div className="muted" style={{ marginTop: "0.45rem" }}>
                Across <Link to="/farmer/plots">{data.totalPlots} registered plot(s)</Link>
              </div>
            </Card>

            <Card title="Active Crops" subtitle="Currently in cultivation">
              <div className="kpi-header-row">
                <div className="kpi-value-lg">{data.activeCrops}</div>
                <div className="service-icon-chip icon-chip-earth" style={{ marginBottom: 0 }}>
                  <SoilIcon />
                </div>
              </div>
              <div className="muted" style={{ marginTop: "0.45rem" }}>
                {data.district || data.state
                  ? [data.district, data.state].filter(Boolean).join(", ")
                  : "Location not set"}
              </div>
            </Card>

            <Card title="Unread Alerts" subtitle="Pending farm notifications">
              <div className="kpi-header-row">
                <div className="kpi-value-lg">{data.unreadNotifications}</div>
                <div className="service-icon-chip icon-chip-gold" style={{ marginBottom: 0 }}>
                  <AlertBellIcon />
                </div>
              </div>
              <div className="muted" style={{ marginTop: "0.45rem" }}>
                {data.weatherSummary
                  ? `${data.weatherSummary.activeAlertsCount} active weather alert(s)`
                  : "No active weather alerts"}
              </div>
            </Card>
          </div>

          <section aria-label="Quick Smart Farming Tools">
            <div className="dashboard-service-grid">
              {QUICK_MODULE_CARDS.map((mod) => (
                <Link
                  key={mod.title}
                  to={mod.to}
                  className="dashboard-service-card"
                >
                  <div className={`service-icon-chip ${mod.toneClass}`}>
                    {mod.icon}
                  </div>
                  <h2 className="service-card-title">{mod.title}</h2>
                  <p className="service-card-desc">{mod.description}</p>
                  <span className="service-card-link">Open {mod.title} →</span>
                </Link>
              ))}
            </div>
          </section>

          <div className="grid-cards">
            <Card
              title="Weather Information"
              subtitle={
                data.weatherSummary
                  ? `Source: ${data.weatherSummary.providerName}`
                  : "Local meteorological summary"
              }
              action={
                data.weatherSummary?.isDemo ? (
                  <StatusBadge tone="warning">DEMO RECORD</StatusBadge>
                ) : data.weatherSummary ? (
                  <StatusBadge tone="success">RECORDED</StatusBadge>
                ) : (
                  <StatusBadge tone="neutral">NO DATA</StatusBadge>
                )
              }
            >
              {data.weatherSummary ? (
                <div className="form-stack">
                  <div>
                    <strong>
                      {formatMetric(data.weatherSummary.tempCurrentC, " °C")}
                    </strong>{" "}
                    — {data.weatherSummary.conditionSummary ?? "Recorded"}
                  </div>
                  <div className="muted">
                    Humidity: {formatMetric(data.weatherSummary.humidityPct, "%")} |
                    Rainfall: {formatMetric(data.weatherSummary.rainfallMm, " mm")} |
                    Wind: {formatMetric(data.weatherSummary.windSpeedKmh, " km/h")}
                  </div>
                </div>
              ) : (
                <EmptyState
                  title="No Weather Snapshot Yet"
                  description="Open Weather & Climate to fetch live Open-Meteo telemetry for your coordinates."
                  action={
                    <Link to="/farmer/weather" className="ui-btn ui-btn-secondary">
                      Open Weather Updates
                    </Link>
                  }
                />
              )}
            </Card>

            <Card
              title="Latest Soil Status"
              subtitle={
                data.latestSoilStatus
                  ? `${data.latestSoilStatus.plotName} (${data.latestSoilStatus.soilType})`
                  : "Soil health & nutrient snapshot"
              }
              action={
                data.latestSoilStatus ? (
                  <StatusBadge tone="primary">
                    {data.latestSoilStatus.source}
                  </StatusBadge>
                ) : (
                  <StatusBadge tone="neutral">NO DATA</StatusBadge>
                )
              }
            >
              {data.latestSoilStatus ? (
                <div className="form-stack">
                  <div>
                    <strong>pH:</strong> {formatMetric(data.latestSoilStatus.ph)} |{" "}
                    <strong>Moisture:</strong>{" "}
                    {formatMetric(data.latestSoilStatus.moisturePct, "%")}
                  </div>
                  <div className="muted">
                    N: {formatMetric(data.latestSoilStatus.nitrogenKgHa, " kg/ha")} |{" "}
                    P: {formatMetric(data.latestSoilStatus.phosphorusKgHa, " kg/ha")} |{" "}
                    K: {formatMetric(data.latestSoilStatus.potassiumKgHa, " kg/ha")}
                  </div>
                </div>
              ) : (
                <EmptyState
                  title="No Soil Readings Recorded"
                  description="Add a farm plot in your profile and record lab or manual soil test readings."
                  action={
                    <Link to="/farmer/soil" className="ui-btn ui-btn-secondary">
                      Go to Soil Monitoring
                    </Link>
                  }
                />
              )}
            </Card>
          </div>

          <Card
            title="Recent AI Recommendation Summary"
            subtitle={
              data.recentRecommendation
                ? `Type: ${data.recentRecommendation.recType} • Model: ${data.recentRecommendation.modelVersion}`
                : "Latest decision-support insight"
            }
            action={
              data.recentRecommendation ? (
                <StatusBadge
                  tone={
                    data.recentRecommendation.isFallback ? "warning" : "success"
                  }
                >
                  {data.recentRecommendation.isFallback
                    ? "FALLBACK / DEMO"
                    : "ML MODEL"}
                </StatusBadge>
              ) : (
                <StatusBadge tone="neutral">NO DATA</StatusBadge>
              )
            }
          >
            {data.recentRecommendation ? (
              <div className="form-stack">
                <p style={{ margin: 0 }}>
                  {data.recentRecommendation.summaryText ??
                    "Recommendation recorded."}
                </p>
                {data.recentRecommendation.warningsText && (
                  <p className="muted" style={{ margin: 0 }}>
                    Note: {data.recentRecommendation.warningsText}
                  </p>
                )}
              </div>
            ) : (
              <EmptyState
                title="No AI Recommendations Yet"
                description="Generate crop, fertilizer, or irrigation recommendations tailored to your plots."
                action={
                  <Link to="/farmer/recommendations" className="ui-btn ui-btn-secondary">
                    Open AI Advisory
                  </Link>
                }
              />
            )}
          </Card>

          <Card
            title="Recent Crops"
            subtitle="Calculated from your crop lifecycle records"
            action={
              <Link to="/farmer/crops" className="ui-btn ui-btn-secondary">
                Manage Crops
              </Link>
            }
          >
            <DataTable
              caption="Recent farmer crops"
              columns={cropColumns}
              rows={data.recentCrops}
              rowKey={(c) => c.id}
              emptyTitle="No Crops Registered Yet"
              emptyDescription="Start by adding your farm plots in My Farm Plots, then register your crops."
            />
          </Card>
        </div>
      )}
    </WorkspaceLayout>
  );
}

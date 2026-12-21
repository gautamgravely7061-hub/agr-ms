import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { ApiClientError } from "../api/client";
import { farmerApi } from "../api/farmerApi";
import { weatherApi } from "../api/weatherApi";
import {
  Button,
  Card,
  DataTable,
  EmptyState,
  ErrorState,
  LoadingState,
  SelectInput,
  StatusBadge,
  type DataColumn,
} from "../components/ui";
import { useToast } from "../context/ToastContext";
import { WorkspaceLayout } from "../layouts/WorkspaceLayout";
import type { FarmPlot } from "../types/farmer";
import type {
  ForecastDayDto,
  HistoricalSnapshotDto,
  WeatherOverviewResponse,
} from "../types/weather";

function fmt(val: number | null, unit = ""): string {
  return val !== null && val !== undefined ? `${val}${unit}` : "—";
}

export function FarmerWeatherPage() {
  const { showToast } = useToast();
  const [plots, setPlots] = useState<FarmPlot[]>([]);
  const [selectedPlotId, setSelectedPlotId] = useState<string>("");
  const [overview, setOverview] = useState<WeatherOverviewResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadWeather = useCallback(
    async (plotIdStr: string, forceRefresh = false) => {
      if (forceRefresh) {
        setRefreshing(true);
      } else {
        setLoading(true);
      }
      setError(null);
      try {
        const pid = plotIdStr ? Number(plotIdStr) : null;
        setOverview(await weatherApi.getOverview(pid, forceRefresh));
      } catch (err) {
        setError(
          err instanceof ApiClientError
            ? err.message
            : "Failed to load weather data."
        );
      } finally {
        setLoading(false);
        setRefreshing(false);
      }
    },
    []
  );

  useEffect(() => {
    farmerApi
      .listPlots()
      .then(setPlots)
      .catch(() => {
        // Plot selector optional; profile coordinates still work
      });
    void loadWeather("", false);
  }, [loadWeather]);

  const handleAcknowledge = async (alertId: number) => {
    try {
      await weatherApi.acknowledgeAlert(alertId);
      showToast({ variant: "success", title: "Alert acknowledged" });
      await loadWeather(selectedPlotId, false);
    } catch (err) {
      showToast({
        variant: "error",
        title: "Action failed",
        message:
          err instanceof ApiClientError
            ? err.message
            : "Could not acknowledge alert.",
      });
    }
  };

  const forecastCols: DataColumn<ForecastDayDto>[] = [
    { key: "date", header: "Forecast Date", render: (d) => <strong>{d.forecastDate}</strong> },
    { key: "cond", header: "Condition", render: (d) => d.conditionSummary ?? "—" },
    { key: "min", header: "Min Temp", render: (d) => fmt(d.tempMinC, " °C") },
    { key: "max", header: "Max Temp", render: (d) => fmt(d.tempMaxC, " °C") },
    { key: "rain", header: "Rainfall", render: (d) => fmt(d.rainfallMm, " mm") },
  ];

  const historyCols: DataColumn<HistoricalSnapshotDto>[] = [
    {
      key: "fetchedAt",
      header: "Recorded At (UTC)",
      render: (h) => new Date(h.fetchedAt).toLocaleString(),
    },
    { key: "provider", header: "Source", render: (h) => h.providerName },
    { key: "temp", header: "Temp", render: (h) => fmt(h.tempCurrentC, " °C") },
    { key: "hum", header: "Humidity", render: (h) => fmt(h.humidityPct, "%") },
    { key: "rain", header: "Rain", render: (h) => fmt(h.rainfallMm, " mm") },
    { key: "cond", header: "Summary", render: (h) => h.conditionSummary ?? "—" },
  ];

  return (
    <WorkspaceLayout title="Weather & Climate Intelligence">
      <div className="form-stack">
        <div className="ui-alert ui-alert-info">
          <strong>Decision Support Notice:</strong> Forecasts and threshold
          alerts are advisory decision-support signals based on Open-Meteo data,
          not guaranteed meteorological warnings.
        </div>

        <Card title="Location & Refresh">
          <div className="form-grid" style={{ alignItems: "end" }}>
            <SelectInput
              label="Coordinate Source"
              value={selectedPlotId}
              options={[
                { value: "", label: "My Farm Profile Location (Default)" },
                ...plots.map((p) => ({
                  value: String(p.id),
                  label: `Plot: ${p.plotName}`,
                })),
              ]}
              onChange={(e) => {
                setSelectedPlotId(e.target.value);
                void loadWeather(e.target.value, false);
              }}
            />
            <div>
              <Button
                variant="secondary"
                loading={refreshing}
                onClick={() => void loadWeather(selectedPlotId, true)}
              >
                Refresh Live Weather
              </Button>
            </div>
          </div>
        </Card>

        {loading ? (
          <LoadingState message="Fetching weather and climate telemetry..." />
        ) : error || !overview ? (
          <ErrorState
            message={error ?? "Weather overview unavailable."}
            onRetry={() => void loadWeather(selectedPlotId, false)}
          />
        ) : (
          <>
            {!overview.locationConfigured ? (
              <Card title="Farm Coordinates Required">
                <EmptyState
                  title="Latitude & Longitude Not Configured"
                  description={overview.statusMessage}
                  action={
                    <Link to="/farmer/profile" className="ui-btn ui-btn-primary">
                      Set Location in Profile
                    </Link>
                  }
                />
              </Card>
            ) : (
              <>
                {overview.staleCacheFallback && (
                  <div className="ui-alert ui-alert-error" role="alert">
                    {overview.statusMessage}
                  </div>
                )}

                <Card
                  title={`Current Conditions — ${overview.locationLabel}`}
                  subtitle={`${overview.statusMessage} (${overview.latitude}, ${overview.longitude})`}
                  action={
                    <StatusBadge
                      tone={
                        overview.providerStatus === "LIVE" ||
                        overview.providerStatus === "CACHED"
                          ? "success"
                          : "warning"
                      }
                    >
                      {overview.providerStatus}
                    </StatusBadge>
                  }
                >
                  {overview.current ? (
                    <div className="form-stack">
                      <div className="grid-cards">
                        <div>
                          <strong>Temperature:</strong>{" "}
                          {fmt(overview.current.tempCurrentC, " °C")}
                        </div>
                        <div>
                          <strong>Humidity:</strong>{" "}
                          {fmt(overview.current.humidityPct, "%")}
                        </div>
                        <div>
                          <strong>Precipitation:</strong>{" "}
                          {fmt(overview.current.rainfallMm, " mm")}
                        </div>
                        <div>
                          <strong>Wind Speed:</strong>{" "}
                          {fmt(overview.current.windSpeedKmh, " km/h")}
                        </div>
                        <div>
                          <strong>Condition:</strong>{" "}
                          {overview.current.conditionSummary ?? "—"}
                        </div>
                        <div>
                          <strong>Fetched:</strong>{" "}
                          {new Date(overview.current.fetchedAt).toLocaleString()}
                        </div>
                      </div>
                      <p className="muted" style={{ margin: 0, fontSize: "0.84rem" }}>
                        {overview.unitsNote}
                      </p>
                    </div>
                  ) : (
                    <EmptyState
                      title="Live Weather Temporarily Unavailable"
                      description={overview.statusMessage}
                    />
                  )}
                </Card>

                <Card
                  title="7-Day Forecast (Predicted)"
                  subtitle={`Alert thresholds: Heavy Rain >= ${overview.thresholds.heavyRainMmPerDay} mm/day • Dry Spell >= ${overview.thresholds.drySpellConsecutiveDays} dry days • Heatwave >= ${overview.thresholds.heatwaveTempC} °C`}
                >
                  <DataTable
                    caption="7-day weather forecast"
                    columns={forecastCols}
                    rows={overview.forecast}
                    rowKey={(d) => d.forecastDate}
                    emptyTitle="No Forecast Data"
                    emptyDescription="Forecast rows will appear once provider telemetry is fetched."
                  />
                </Card>
              </>
            )}

            <Card title="Climate-Based Farming Suggestions">
              <ul style={{ margin: 0, paddingLeft: "1.2rem" }}>
                {overview.climateSuggestions.map((tip) => (
                  <li key={tip} style={{ marginBottom: "0.4rem" }}>
                    {tip}
                  </li>
                ))}
              </ul>
            </Card>

            <Card
              title="Weather & Climate Alerts"
              subtitle="Threshold-triggered advisories and demo alerts"
            >
              {overview.alerts.length === 0 ? (
                <EmptyState
                  title="No Weather Alerts"
                  description="Alerts appear automatically when forecast precipitation, dry spells, or heat exceed configured thresholds."
                />
              ) : (
                <div className="form-stack">
                  {overview.alerts.map((alert) => (
                    <div
                      key={alert.id}
                      className="ui-card"
                      style={{ padding: "1rem" }}
                    >
                      <div className="ui-card-header">
                        <div>
                          <strong>{alert.title}</strong>
                          {alert.thresholdDetails && (
                            <div className="muted">{alert.thresholdDetails}</div>
                          )}
                        </div>
                        <div className="row-gap">
                          {alert.demo && (
                            <StatusBadge tone="warning">DEMO</StatusBadge>
                          )}
                          <StatusBadge
                            tone={
                              alert.severity === "CRITICAL"
                                ? "error"
                                : alert.severity === "WARNING"
                                  ? "warning"
                                  : "primary"
                            }
                          >
                            {alert.severity}
                          </StatusBadge>
                          {alert.acknowledgedAt ? (
                            <StatusBadge tone="success">ACKNOWLEDGED</StatusBadge>
                          ) : (
                            <Button
                              variant="secondary"
                              onClick={() => void handleAcknowledge(alert.id)}
                            >
                              Acknowledge
                            </Button>
                          )}
                        </div>
                      </div>
                      <p style={{ margin: 0 }}>{alert.description}</p>
                    </div>
                  ))}
                </div>
              )}
            </Card>

            <Card
              title="Historical Weather Snapshots (Recorded Archive)"
              subtitle="Past observed snapshots stored in MySQL (kept strictly separate from future forecast data)"
            >
              <DataTable
                caption="Historical weather snapshots"
                columns={historyCols}
                rows={overview.historicalSnapshots}
                rowKey={(h) => h.id}
                emptyTitle="No Historical Snapshots Yet"
                emptyDescription="Each live weather fetch archives a timestamped snapshot here."
              />
            </Card>
          </>
        )}
      </div>
    </WorkspaceLayout>
  );
}

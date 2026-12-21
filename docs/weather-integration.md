# Weather & Climate Integration (`Open-Meteo`)

## Provider Abstraction
- **Interface:** `com.agrms.backend.weather.WeatherProvider`
- **Default Implementation:** `OpenMeteoWeatherProvider` calling Open-Meteo (`https://api.open-meteo.com/v1/forecast`) with 3s connect timeout and 5s read timeout.
- **No Frontend Secrets:** All weather requests happen exclusively inside Spring Boot; no API keys or provider credentials exist in React.

## Units, Timezones & Data Separation
- **Units:** Metric (`°C`, `%`, `mm`, `km/h`).
- **Timezones:** Snapshot fetch/expiry timestamps are persisted in UTC (`Instant`), while daily forecast dates use `timezone=auto` for the farm's coordinates.
- **Forecast vs. Historical Archive:** `DAILY_FORECAST` snapshots are kept separate from `CURRENT` / `HISTORICAL` snapshots archived over time in `weather_snapshots`.

## Caching, Outage Resilience & Configurable Alert Thresholds
- **Cache TTL:** `WEATHER_CACHE_TTL_MINUTES` (default `20` minutes).
- **Outage Handling:** Timeouts, HTTP `429`, or `5xx` errors throw `WeatherProviderUnavailableException`, and `WeatherService` degrades gracefully to the latest stored snapshot (`UNAVAILABLE_USING_CACHE`) or an informative `UNAVAILABLE_NO_CACHE` state.
- **Configurable Thresholds (`application.properties` / `.env`):**
  - `WEATHER_ALERT_HEAVY_RAIN_MM` (default `50.0` mm/day)
  - `WEATHER_ALERT_DRY_SPELL_DAYS` (default `5` consecutive days `< 1 mm`)
  - `WEATHER_ALERT_HEATWAVE_TEMP_C` (default `40.0` °C)
- **Disclaimer:** Threshold alerts are decision-support aids, not guaranteed meteorological warnings.

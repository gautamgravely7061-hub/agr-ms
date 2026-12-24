import { useEffect, useState, type ReactNode } from "react";
import { Link } from "react-router-dom";
import { API_BASE_URL } from "../api/client";
import {
  AiSparkIcon,
  Card,
  CropIcon,
  SoilIcon,
  StatusBadge,
  SupportIcon,
  WeatherIcon,
} from "../components/ui";
import { useAuth } from "../context/AuthContext";
import { PublicLayout } from "../layouts/PublicLayout";

interface HealthResponse {
  status: string;
  service: string;
  version: string;
}

interface HomeService {
  title: string;
  description: string;
  to: string;
  ctaLabel: string;
  toneClass: string;
  icon: ReactNode;
}

const FARMER_SERVICES: HomeService[] = [
  {
    title: "Smart Crop Recommendation",
    description:
      "Our flagship ML feature: enter soil NPK, pH, season, and climate data to discover ranked best-fit crops.",
    to: "/farmer/recommendations?mode=CROP",
    ctaLabel: "Launch Smart Crop AI",
    toneClass: "icon-chip-gold",
    icon: <AiSparkIcon width={24} height={24} />,
  },
  {
    title: "Farm Plot Management",
    description:
      "Register and organize your agricultural plots with area units, irrigation sources, and GPS coordinates.",
    to: "/farmer/plots",
    ctaLabel: "Manage My Plots",
    toneClass: "icon-chip-green",
    icon: <SoilIcon width={24} height={24} />,
  },
  {
    title: "Crop Management",
    description:
      "Track sowing & harvest dates, growth stages, fertilizer logs, and full cultivation timelines.",
    to: "/farmer/crops",
    ctaLabel: "Manage Crops",
    toneClass: "icon-chip-green",
    icon: <CropIcon width={24} height={24} />,
  },
  {
    title: "Soil Health Information",
    description:
      "Record lab and sensor NPK, pH, and moisture readings alongside benchmark soil nutrient guides.",
    to: "/farmer/soil",
    ctaLabel: "Inspect Soil Health",
    toneClass: "icon-chip-earth",
    icon: <SoilIcon width={24} height={24} />,
  },
  {
    title: "Weather Information",
    description:
      "View 7-day Open-Meteo forecasts matched to your farm coordinates with rain and heatwave alerts.",
    to: "/farmer/weather",
    ctaLabel: "Check Weather",
    toneClass: "icon-chip-gold",
    icon: <WeatherIcon width={24} height={24} />,
  },
  {
    title: "Fertilizer Recommendation",
    description:
      "Receive tailored N-P-K gap guidance and stage-wise nutrient dosing based on plot soil tests.",
    to: "/farmer/recommendations?mode=FERTILIZER",
    ctaLabel: "Get Fertilizer Guide",
    toneClass: "icon-chip-earth",
    icon: <CropIcon width={24} height={24} />,
  },
  {
    title: "Irrigation Management",
    description:
      "Schedule watering sessions, log water volumes in liters, and use rain-aware AI irrigation timing.",
    to: "/farmer/irrigation",
    ctaLabel: "Manage Irrigation",
    toneClass: "icon-chip-green",
    icon: <WeatherIcon width={24} height={24} />,
  },
  {
    title: "Government Agriculture Schemes",
    description:
      "Browse PM-KISAN, PMFBY insurance, Soil Health Card, KCC loans, PMKSY drip subsidies & mandi rates.",
    to: "/farmer-support?section=schemes",
    ctaLabel: "Explore Govt Schemes",
    toneClass: "icon-chip-gold",
    icon: <SupportIcon width={24} height={24} />,
  },
];

export function LandingPage() {
  const { session } = useAuth();
  const [health, setHealth] = useState<HealthResponse | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const controller = new AbortController();
    fetch(`${API_BASE_URL}/health`, { signal: controller.signal })
      .then((res) => {
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        return res.json() as Promise<HealthResponse>;
      })
      .then(setHealth)
      .catch((err) => {
        if (err instanceof DOMException && err.name === "AbortError") return;
        setError(err instanceof Error ? err.message : "Backend unreachable");
      });
    return () => controller.abort();
  }, []);

  const getStartedRoute = session
    ? session.user.role === "ADMIN"
      ? "/admin"
      : "/farmer/dashboard"
    : "/register";

  const getStartedLabel = session ? "Open Workspace" : "Get Started";

  return (
    <PublicLayout>
      <div className="form-stack" style={{ gap: "1.75rem" }}>
        <section className="home-hero" aria-labelledby="home-hero-title">
          <img
            src="/images/hero-farm.jpg"
            alt="Sunlit terraced green agricultural farmland"
            className="home-hero-bg"
            decoding="async"
            fetchPriority="high"
          />
          <div className="home-hero-overlay" />

          <div className="home-hero-content">
            <div className="home-hero-badges">
              <span className="hero-nature-pill">Nature + Smart Agriculture</span>
              {health ? (
                <StatusBadge tone="success">
                  API {health.status} (v{health.version})
                </StatusBadge>
              ) : error ? (
                <StatusBadge tone="warning">API Offline</StatusBadge>
              ) : (
                <StatusBadge tone="neutral">Checking API...</StatusBadge>
              )}
            </div>

            <h1 id="home-hero-title" className="home-hero-title">
              Smart Farming, Better Future
            </h1>
            <p className="home-hero-subtitle">
              Helping farmers cultivate healthier harvests with live weather
              intelligence, soil nutrient analytics, crop lifecycle tracking, and
              AI-guided agricultural recommendations.
            </p>

            <div className="home-hero-actions">
              <Link to={getStartedRoute} className="ui-btn ui-btn-gold ui-btn-lg">
                {getStartedLabel}
              </Link>
              <a
                href="#explore-services"
                className="ui-btn ui-btn-hero-outline ui-btn-lg"
              >
                Explore Services
              </a>
              <Link to="/about" className="ui-btn ui-btn-hero-outline ui-btn-lg">
                About AgriSmart
              </Link>
            </div>

            {error && (
              <p className="home-hero-note">
                Backend note: {error}. Start Spring Boot on port 8080 for full live
                workspace features.
              </p>
            )}
          </div>
        </section>

        <section id="explore-services" aria-labelledby="services-heading">
          <div className="section-heading-row">
            <div>
              <span className="section-eyebrow">Built for Every Grower</span>
              <h2 id="services-heading" className="section-title">
                Explore Agricultural Services
              </h2>
            </div>
            <Link to="/farmer-support" className="ui-btn ui-btn-secondary">
              Open Farmer Support Center
            </Link>
          </div>

          <div className="dashboard-service-grid" style={{ marginTop: "1rem" }}>
            {FARMER_SERVICES.map((service) => {
              const isPublicService =
                service.to.startsWith("/farmer-support") ||
                service.to.startsWith("/schemes") ||
                service.to === "/about";
              const target =
                isPublicService || session
                  ? service.to
                  : "/login";
              return (
                <Link
                  key={service.title}
                  to={target}
                  className="dashboard-service-card"
                >
                  <div className={`service-icon-chip ${service.toneClass}`}>
                    {service.icon}
                  </div>
                  <h3 className="service-card-title">{service.title}</h3>
                  <p className="service-card-desc">{service.description}</p>
                  <span className="service-card-link">{service.ctaLabel} →</span>
                </Link>
              );
            })}
          </div>
        </section>

        <section className="home-story-grid" aria-label="Sustainable Farming Highlights">
          <Card className="story-visual-card">
            <div className="story-visual-layout">
              <img
                src="/images/soil-sprout.jpg"
                alt="Healthy hands holding dark loamy soil with a fresh green sprout"
                className="story-photo"
                loading="lazy"
                decoding="async"
              />
              <div>
                <StatusBadge tone="primary">Soil First Precision</StatusBadge>
                <h3 style={{ margin: "0.6rem 0 0.35rem" }}>
                  Balanced Soil, Stronger Roots
                </h3>
                <p className="muted" style={{ margin: "0 0 0.85rem" }}>
                  Track lab and field NPK readings alongside soil pH benchmarks so
                  every fertilizer application matches crop need instead of guesswork.
                </p>
                <Link
                  to={session ? "/farmer/soil" : "/farmer-support"}
                  className="ui-btn ui-btn-secondary"
                >
                  Explore Soil &amp; Fertilizer Guide
                </Link>
              </div>
            </div>
          </Card>

          <Card className="story-visual-card">
            <div className="story-visual-layout">
              <img
                src="/images/smart-irrigation.jpg"
                alt="Smart drip-irrigated green farm field at sunrise"
                className="story-photo"
                loading="lazy"
                decoding="async"
              />
              <div>
                <StatusBadge tone="warning">Climate &amp; Irrigation</StatusBadge>
                <h3 style={{ margin: "0.6rem 0 0.35rem" }}>
                  Weather-Smart Field Decisions
                </h3>
                <p className="muted" style={{ margin: "0 0 0.85rem" }}>
                  Combine 7-day rain and temperature forecasts with crop stage water
                  schedules, timely reminders, and farmer support advisories.
                </p>
                <Link
                  to={session ? "/farmer/weather" : "/register"}
                  className="ui-btn ui-btn-primary"
                >
                  {session ? "View Weather & Alerts" : "Create Free Farmer Account"}
                </Link>
              </div>
            </div>
          </Card>
        </section>
      </div>
    </PublicLayout>
  );
}

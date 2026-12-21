import { Link } from "react-router-dom";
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

const ABOUT_SERVICES = [
  {
    title: "Crop Management",
    detail:
      "Track plot-level sowing dates, expected harvests, lifecycle status, fertilizer applications, and irrigation schedules.",
    to: "/farmer/crops",
    icon: <CropIcon width={22} height={22} />,
    tone: "icon-chip-green",
  },
  {
    title: "Soil Health Information",
    detail:
      "Store soil profiles alongside lab, sensor, and manual N, P, K, pH, and moisture readings with benchmark comparisons.",
    to: "/farmer/soil",
    icon: <SoilIcon width={22} height={22} />,
    tone: "icon-chip-earth",
  },
  {
    title: "Weather Information",
    detail:
      "Fetch live 7-day Open-Meteo forecasts matched to farm coordinates with automatic rain, dry-spell, and heatwave alerts.",
    to: "/farmer/weather",
    icon: <WeatherIcon width={22} height={22} />,
    tone: "icon-chip-gold",
  },
  {
    title: "Smart Crop Recommendation",
    detail:
      "Combine N-P-K, pH, season, soil type, and climate inputs using our FastAPI scikit-learn Random Forest engine.",
    to: "/farmer/recommendations?mode=CROP",
    icon: <AiSparkIcon width={22} height={22} />,
    tone: "icon-chip-green",
  },
  {
    title: "Fertilizer & Irrigation Management",
    detail:
      "Get nutrient gap guidance, moisture-aware irrigation scheduling, and one-click water schedule status tracking.",
    to: "/farmer/irrigation",
    icon: <WeatherIcon width={22} height={22} />,
    tone: "icon-chip-green",
  },
  {
    title: "Farm Plot & Schemes Hub",
    detail:
      "Organize named agricultural plots with GPS coordinates and explore central farmer welfare schemes and mandi benchmarks.",
    to: "/farmer/plots",
    icon: <SupportIcon width={22} height={22} />,
    tone: "icon-chip-gold",
  },
];

export function AboutPage() {
  const { session } = useAuth();

  return (
    <PublicLayout>
      <div className="form-stack" style={{ gap: "1.5rem" }}>
        <section className="support-hero" aria-labelledby="about-heading">
          <div className="support-hero-top">
            <div>
              <div className="row-gap" style={{ marginBottom: "0.65rem" }}>
                <StatusBadge tone="success">AgriSmart Platform</StatusBadge>
                <StatusBadge tone="primary">Green + Smart Agriculture</StatusBadge>
              </div>
              <h1 id="about-heading" className="support-hero-title">
                About AgriSmart – Smart Farming System
              </h1>
              <p className="support-hero-subtitle">
                AgriSmart is a three-tier Smart Agriculture Management System
                designed to empower farmers and agricultural administrators with
                structured farm records, real-time climate awareness, soil
                diagnostics, and transparent AI-based crop recommendations.
              </p>
            </div>
            <div className="row-gap">
              <Link
                to={
                  session
                    ? session.user.role === "ADMIN"
                      ? "/admin"
                      : "/farmer/dashboard"
                    : "/register"
                }
                className="ui-btn ui-btn-gold"
              >
                {session ? "Open My Workspace" : "Register Free Account"}
              </Link>
              <Link
                to="/farmer-support"
                className="ui-btn ui-btn-hero-outline"
              >
                Farmer Support Center
              </Link>
            </div>
          </div>
        </section>

        <div className="home-story-grid">
          <Card
            title="Mission & Farmer Impact"
            subtitle="Why we built AgriSmart for modern agriculture"
          >
            <div className="form-stack">
              <p style={{ margin: 0 }}>
                Traditional farm decision-making often suffers from scattered
                paper logs, guesswork fertilizer usage, and sudden weather
                changes. AgriSmart unifies farm plots, crop lifecycles, soil lab
                history, weather telemetry, and government scheme awareness inside
                one responsive web and mobile PWA portal.
              </p>
              <p className="muted" style={{ margin: 0 }}>
                Every farmer retains private, role-protected ownership of their
                plots, soil readings, crop photographs, and saved AI advisory
                records stored reliably in MySQL.
              </p>
            </div>
          </Card>

          <Card
            title="Three-Tier System Architecture"
            subtitle="Production-aligned technologies powering AgriSmart"
          >
            <ul className="support-meta-list" style={{ marginTop: 0, lineHeight: 1.7 }}>
              <li>
                <strong>Frontend Layer:</strong> React 19, TypeScript, Vite 6,
                React Router, responsive green-and-white UI &amp; installable PWA.
              </li>
              <li>
                <strong>Backend API Layer:</strong> Java Spring Boot 3.5.0 REST
                API with BCrypt passwords, JWT + refresh tokens, Flyway SQL
                migrations, and Open-Meteo weather integration.
              </li>
              <li>
                <strong>Database Layer:</strong> MySQL 8.0 normalized relational
                schema storing users, farmer profiles, farm plots, crops, soil
                readings, schedules, alerts, and recommendation audit history.
              </li>
              <li>
                <strong>AI / ML Microservice:</strong> Python FastAPI +
                scikit-learn Random Forest classifier trained on 2,200 labeled
                crop-soil-weather records plus rules-based fertilizer &amp;
                irrigation engines.
              </li>
            </ul>
          </Card>
        </div>

        <section aria-labelledby="about-services-title">
          <div className="section-heading-row" style={{ marginBottom: "1rem" }}>
            <div>
              <span className="section-eyebrow">Connected Modules</span>
              <h2 id="about-services-title" className="section-title">
                Core Services Inside AgriSmart
              </h2>
            </div>
            <Link to="/" className="ui-btn ui-btn-secondary">
              Back to Home
            </Link>
          </div>

          <div className="dashboard-service-grid">
            {ABOUT_SERVICES.map((item) => {
              const target =
                session ||
                item.to.startsWith("/farmer-support") ||
                item.to === "/"
                  ? item.to
                  : "/login";
              return (
                <Link
                  key={item.title}
                  to={target}
                  className="dashboard-service-card"
                >
                  <div className={`service-icon-chip ${item.tone}`}>
                    {item.icon}
                  </div>
                  <h3 className="service-card-title">{item.title}</h3>
                  <p className="service-card-desc">{item.detail}</p>
                  <span className="service-card-link">Explore Service →</span>
                </Link>
              );
            })}
          </div>
        </section>

        <Card
          title="Quick Portal Navigation"
          subtitle="Move directly across public portals and agricultural tools"
        >
          <div className="row-gap">
            <Link to="/" className="ui-btn ui-btn-secondary">
              Home
            </Link>
            <Link to="/farmer-support?section=schemes" className="ui-btn ui-btn-secondary">
              Government Schemes
            </Link>
            {!session ? (
              <>
                <Link to="/login" className="ui-btn ui-btn-primary">
                  Farmer Login
                </Link>
                <Link to="/register" className="ui-btn ui-btn-gold">
                  Farmer Registration
                </Link>
                <Link to="/admin/login" className="ui-btn ui-btn-ghost">
                  Admin Login
                </Link>
              </>
            ) : (
              <>
                <Link
                  to={
                    session.user.role === "ADMIN"
                      ? "/admin"
                      : "/farmer/dashboard"
                  }
                  className="ui-btn ui-btn-primary"
                >
                  Dashboard
                </Link>
                {session.user.role === "FARMER" && (
                  <>
                    <Link to="/farmer/plots" className="ui-btn ui-btn-secondary">
                      My Farm Plots
                    </Link>
                    <Link
                      to="/farmer/recommendations?mode=CROP"
                      className="ui-btn ui-btn-gold"
                    >
                      Smart Crop Advisor
                    </Link>
                  </>
                )}
              </>
            )}
          </div>
        </Card>
      </div>
    </PublicLayout>
  );
}

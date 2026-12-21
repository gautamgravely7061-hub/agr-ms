import { Link } from "react-router-dom";
import { StatusBadge } from "../ui";
import { useAuth } from "../../context/AuthContext";

export type SupportSectionFilter =
  | "all"
  | "weather"
  | "ai"
  | "advisory"
  | "fertilizer"
  | "schemes"
  | "market"
  | "help";

export const SUPPORT_SECTIONS: Array<{ id: SupportSectionFilter; label: string }> = [
  { id: "all", label: "All Modules (7)" },
  { id: "schemes", label: "Government Schemes" },
  { id: "advisory", label: "Crop Advisory" },
  { id: "weather", label: "Weather Updates" },
  { id: "market", label: "Market Prices" },
  { id: "fertilizer", label: "Fertilizer Guide" },
  { id: "ai", label: "AI Recommendations" },
  { id: "help", label: "Farmer Help Center" },
];

interface SupportHeroAndNavProps {
  activeSection: SupportSectionFilter;
  onSelectSection: (section: SupportSectionFilter) => void;
  apiOnline: boolean | null;
}

export function SupportHeroAndNav({
  activeSection,
  onSelectSection,
  apiOnline,
}: SupportHeroAndNavProps) {
  const { session } = useAuth();
  const isFarmer = session?.user.role === "FARMER";

  return (
    <section className="support-hero" aria-labelledby="support-hero-heading">
      <div className="support-hero-top">
        <div>
          <div className="row-gap" style={{ marginBottom: "0.65rem" }}>
            <StatusBadge tone={isFarmer ? "success" : "neutral"}>
              {isFarmer
                ? `Connected as Farmer: ${session.user.fullName}`
                : "Public Support Mode"}
            </StatusBadge>
            <StatusBadge
              tone={
                apiOnline === true
                  ? "success"
                  : apiOnline === false
                    ? "warning"
                    : "neutral"
              }
            >
              {apiOnline === true
                ? "Backend API Connected"
                : apiOnline === false
                  ? "Backend Offline (Preview Mode)"
                  : "Checking Backend..."}
            </StatusBadge>
          </div>
          <h1 id="support-hero-heading" className="support-hero-title">
            Farmer Support Center
          </h1>
          <p className="support-hero-subtitle">
            Unified hub for government schemes, seasonal crop advisory, live
            weather updates, mandi price benchmarks, soil &amp; fertilizer guidance,
            AI crop recommendations, and 24x7 farmer helpdesk resources.
          </p>
        </div>

        <div className="row-gap">
          {isFarmer ? (
            <Link to="/farmer/dashboard" className="ui-btn ui-btn-secondary">
              Go to Farmer Dashboard
            </Link>
          ) : !session ? (
            <>
              <Link to="/login" className="ui-btn ui-btn-secondary">
                Farmer Sign In
              </Link>
              <Link to="/register" className="ui-btn ui-btn-hero-outline">
                Create Account
              </Link>
            </>
          ) : (
            <Link to="/admin" className="ui-btn ui-btn-secondary">
              Open Admin Portal
            </Link>
          )}
        </div>
      </div>

      <div className="support-jump-bar" role="tablist" aria-label="Filter Support Center modules">
        {SUPPORT_SECTIONS.map((sec) => (
          <button
            key={sec.id}
            type="button"
            role="tab"
            aria-selected={activeSection === sec.id}
            className={`support-pill-btn ${activeSection === sec.id ? "active" : ""}`}
            onClick={() => onSelectSection(sec.id)}
          >
            {sec.label}
          </button>
        ))}
      </div>
    </section>
  );
}

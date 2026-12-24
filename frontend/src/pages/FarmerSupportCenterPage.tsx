import { useEffect, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { checkBackendHealthCached } from "../api/client";
import { farmerApi } from "../api/farmerApi";
import { SupportAdvisoryAndFertilizerSection } from "../components/support/SupportAdvisoryAndFertilizerSection";
import {
  SupportHeroAndNav,
  type SupportSectionFilter,
} from "../components/support/SupportHeroAndNav";
import { SupportHelpCenterSection } from "../components/support/SupportHelpCenterSection";
import { SupportSchemesAndMarketSection } from "../components/support/SupportSchemesAndMarketSection";
import { SupportWeatherAndAiSection } from "../components/support/SupportWeatherAndAiSection";
import { useAuth } from "../context/AuthContext";
import { PublicLayout } from "../layouts/PublicLayout";
import type { FarmPlot } from "../types/farmer";

const VALID_SECTIONS: SupportSectionFilter[] = [
  "all",
  "schemes",
  "advisory",
  "weather",
  "market",
  "fertilizer",
  "ai",
  "help",
];

function resolveSection(
  param: string | null,
  fallback: SupportSectionFilter
): SupportSectionFilter {
  if (param && VALID_SECTIONS.includes(param as SupportSectionFilter)) {
    return param as SupportSectionFilter;
  }
  return fallback;
}

export function FarmerSupportCenterPage({
  defaultSection = "all",
}: {
  defaultSection?: SupportSectionFilter;
}) {
  const { session } = useAuth();
  const isFarmer = session?.user.role === "FARMER";
  const [searchParams, setSearchParams] = useSearchParams();

  const [activeSection, setActiveSection] = useState<SupportSectionFilter>(() =>
    resolveSection(searchParams.get("section"), defaultSection)
  );
  const [apiOnline, setApiOnline] = useState<boolean | null>(null);
  const [plots, setPlots] = useState<FarmPlot[]>([]);

  useEffect(() => {
    setActiveSection(resolveSection(searchParams.get("section"), defaultSection));
  }, [searchParams, defaultSection]);

  const handleSelectSection = (next: SupportSectionFilter) => {
    setActiveSection(next);
    if (next === "all") {
      setSearchParams({});
    } else {
      setSearchParams({ section: next });
    }
  };

  useEffect(() => {
    let active = true;
    checkBackendHealthCached().then((ok) => {
      if (active) setApiOnline(ok);
    });
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    if (!isFarmer) {
      setPlots([]);
      return;
    }
    farmerApi
      .listPlots()
      .then(setPlots)
      .catch(() => setPlots([]));
  }, [isFarmer]);

  const showAll = activeSection === "all";

  return (
    <PublicLayout>
      <div className="form-stack" style={{ gap: "1.35rem" }}>
        <SupportHeroAndNav
          activeSection={activeSection}
          onSelectSection={handleSelectSection}
          apiOnline={apiOnline}
        />

        {(showAll || activeSection === "weather" || activeSection === "ai") && (
          <SupportWeatherAndAiSection
            isFarmer={isFarmer}
            plots={plots}
            showWeather={showAll || activeSection === "weather"}
            showAi={showAll || activeSection === "ai"}
          />
        )}

        {(showAll ||
          activeSection === "advisory" ||
          activeSection === "fertilizer") && (
          <SupportAdvisoryAndFertilizerSection
            isFarmer={isFarmer}
            plots={plots}
            showAdvisory={showAll || activeSection === "advisory"}
            showFertilizer={showAll || activeSection === "fertilizer"}
          />
        )}

        {(showAll ||
          activeSection === "schemes" ||
          activeSection === "market") && (
          <SupportSchemesAndMarketSection
            showSchemes={showAll || activeSection === "schemes"}
            showMarket={showAll || activeSection === "market"}
          />
        )}

        {(showAll || activeSection === "help") && (
          <SupportHelpCenterSection isFarmer={isFarmer} />
        )}
      </div>
    </PublicLayout>
  );
}

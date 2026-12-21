import { useState } from "react";
import {
  GOVERNMENT_SCHEMES,
  MARKET_PRICES_REFERENCE,
  type MarketPriceRow,
} from "../../data/farmerSupportData";
import {
  Card,
  DataTable,
  EmptyState,
  SelectInput,
  StatusBadge,
  TextInput,
  type DataColumn,
} from "../ui";

interface SupportSchemesAndMarketSectionProps {
  showSchemes: boolean;
  showMarket: boolean;
}

export function SupportSchemesAndMarketSection({
  showSchemes,
  showMarket,
}: SupportSchemesAndMarketSectionProps) {
  const [schemeQuery, setSchemeQuery] = useState("");
  const [schemeCategory, setSchemeCategory] = useState("");

  const [marketQuery, setMarketQuery] = useState("");
  const [marketSeason, setMarketSeason] = useState("");

  const filteredSchemes = GOVERNMENT_SCHEMES.filter((scheme) => {
    const matchCategory = !schemeCategory || scheme.category === schemeCategory;
    const q = schemeQuery.trim().toLowerCase();
    const matchQuery =
      !q ||
      scheme.name.toLowerCase().includes(q) ||
      scheme.benefitSummary.toLowerCase().includes(q) ||
      scheme.eligibility.toLowerCase().includes(q);
    return matchCategory && matchQuery;
  });

  const filteredMarketRows = MARKET_PRICES_REFERENCE.filter((row) => {
    const matchSeason = !marketSeason || row.season === marketSeason;
    const q = marketQuery.trim().toLowerCase();
    const matchQuery =
      !q ||
      row.crop.toLowerCase().includes(q) ||
      row.mandi.toLowerCase().includes(q) ||
      row.state.toLowerCase().includes(q);
    return matchSeason && matchQuery;
  });

  const marketCols: DataColumn<MarketPriceRow>[] = [
    {
      key: "crop",
      header: "Crop & Variety",
      render: (r) => (
        <div>
          <strong>{r.crop}</strong>
          <div className="muted" style={{ fontSize: "0.8rem" }}>
            {r.variety}
          </div>
        </div>
      ),
    },
    {
      key: "mandi",
      header: "Mandi / State",
      render: (r) => (
        <div>
          <span>{r.mandi}</span>
          <div className="muted" style={{ fontSize: "0.8rem" }}>
            {r.state} ({r.season})
          </div>
        </div>
      ),
    },
    {
      key: "range",
      header: "Min – Max (Rs./Qtl)",
      render: (r) => `Rs. ${r.minPriceInr.toLocaleString()} – ${r.maxPriceInr.toLocaleString()}`,
    },
    {
      key: "modal",
      header: "Modal Price",
      render: (r) => <strong>Rs. {r.modalPriceInr.toLocaleString()}/qtl</strong>,
    },
    {
      key: "msp",
      header: "MSP Ref",
      render: (r) => (r.mspInr ? `Rs. ${r.mspInr.toLocaleString()}` : "Non-MSP"),
    },
    {
      key: "trend",
      header: "Trend",
      render: (r) => (
        <StatusBadge
          tone={
            r.trend === "UP"
              ? "success"
              : r.trend === "DOWN"
                ? "warning"
                : "neutral"
          }
        >
          {r.trend}
        </StatusBadge>
      ),
    },
  ];

  return (
    <>
      {showSchemes && (
        <Card
          title="Government Schemes for Farmers"
          subtitle="Key central income, insurance, soil, micro-irrigation, and digital mandi programs with document checklists."
          action={<StatusBadge tone="primary">6 Key Schemes</StatusBadge>}
        >
          <div className="form-stack">
            <div className="form-grid">
              <TextInput
                label="Search Schemes"
                placeholder="e.g. PM-KISAN, Insurance, Drip, Credit..."
                value={schemeQuery}
                onChange={(e) => setSchemeQuery(e.target.value)}
              />
              <SelectInput
                label="Scheme Category"
                value={schemeCategory}
                onChange={(e) => setSchemeCategory(e.target.value)}
                options={[
                  { value: "", label: "All Categories" },
                  { value: "Income Support", label: "Income Support" },
                  { value: "Crop Insurance", label: "Crop Insurance" },
                  { value: "Soil & Inputs", label: "Soil & Inputs" },
                  { value: "Irrigation", label: "Irrigation" },
                  { value: "Credit & Market", label: "Credit & Market" },
                ]}
              />
            </div>

            {filteredSchemes.length === 0 ? (
              <EmptyState
                title="No schemes match your filter"
                description="Reset your search text or select All Categories."
              />
            ) : (
              <div className="grid-cards">
                {filteredSchemes.map((scheme) => (
                  <article key={scheme.id} className="support-subcard">
                    <div className="row-gap" style={{ justifyContent: "space-between" }}>
                      <StatusBadge tone="primary">{scheme.category}</StatusBadge>
                      <StatusBadge tone="success">{scheme.badgeText}</StatusBadge>
                    </div>
                    <h3 style={{ marginTop: "0.55rem" }}>{scheme.name}</h3>
                    <p className="muted" style={{ margin: "0.3rem 0", fontSize: "0.88rem" }}>
                      {scheme.benefitSummary}
                    </p>
                    <p style={{ margin: "0.4rem 0 0", fontSize: "0.84rem" }}>
                      <strong>Eligibility:</strong> {scheme.eligibility}
                    </p>
                    <ul className="support-meta-list">
                      {scheme.documents.map((doc) => (
                        <li key={doc}>{doc}</li>
                      ))}
                    </ul>
                    <div style={{ marginTop: "0.75rem" }}>
                      <a
                        href={scheme.officialUrl}
                        target="_blank"
                        rel="noreferrer"
                        className="ui-btn ui-btn-secondary"
                      >
                        Official Portal
                      </a>
                    </div>
                  </article>
                ))}
              </div>
            )}

            <div className="support-earth-banner">
              Informational summary only: always verify enrollment cut-off dates and
              state-level subsidy percentages on official government portals before applying.
            </div>
          </div>
        </Card>
      )}

      {showMarket && (
        <Card
          title="Market Prices & MSP Reference Board"
          subtitle="Compare representative mandi rates per quintal alongside MSP benchmarks."
          action={<StatusBadge tone="warning">Reference Sample Rates</StatusBadge>}
        >
          <div className="form-stack">
            <div className="form-grid">
              <TextInput
                label="Search Crop, Mandi, or State"
                placeholder="e.g. Wheat, Nashik, Mustard..."
                value={marketQuery}
                onChange={(e) => setMarketQuery(e.target.value)}
              />
              <SelectInput
                label="Filter by Season"
                value={marketSeason}
                onChange={(e) => setMarketSeason(e.target.value)}
                options={[
                  { value: "", label: "All Seasons" },
                  { value: "KHARIF", label: "Kharif" },
                  { value: "RABI", label: "Rabi" },
                  { value: "ZAID", label: "Zaid" },
                ]}
              />
            </div>

            <DataTable
              caption="Market Prices Reference Table"
              columns={marketCols}
              rows={filteredMarketRows}
              rowKey={(r) => r.id}
              emptyTitle="No matching mandi rates"
              emptyDescription="Try searching for another crop or mandi location."
            />

            <p className="muted" style={{ margin: 0, fontSize: "0.83rem" }}>
              Note: This board provides indicative reference pricing because no external
              live APMC/e-NAM mandi price feed is connected in this release.
            </p>
          </div>
        </Card>
      )}
    </>
  );
}

export interface GovernmentScheme {
  id: string;
  name: string;
  category:
    | "Income Support"
    | "Crop Insurance"
    | "Soil & Inputs"
    | "Irrigation"
    | "Credit & Market";
  benefitSummary: string;
  eligibility: string;
  documents: string[];
  officialUrl: string;
  badgeText: string;
}

export interface MarketPriceRow {
  id: string;
  crop: string;
  variety: string;
  mandi: string;
  state: string;
  season: "KHARIF" | "RABI" | "ZAID";
  minPriceInr: number;
  maxPriceInr: number;
  modalPriceInr: number;
  mspInr: number | null;
  trend: "UP" | "STEADY" | "DOWN";
}

export interface FertilizerStageGuide {
  stage: "Basal (Sowing)" | "Vegetative Growth" | "Flowering / Booting" | "Fruiting / Grain Fill";
  focusNutrients: string;
  recommendedInputs: string;
  guidance: string;
}

export interface SupportFaq {
  id: string;
  category: "Platform & Account" | "Soil & Fertilizer" | "Weather & AI" | "Crops & Monitoring";
  question: string;
  answer: string;
}

export interface PublicWeatherHub {
  id: string;
  label: string;
  latitude: number;
  longitude: number;
}

export const PUBLIC_WEATHER_HUBS: PublicWeatherHub[] = [
  { id: "nashik", label: "Nashik, Maharashtra", latitude: 19.9975, longitude: 73.7898 },
  { id: "pune", label: "Pune, Maharashtra", latitude: 18.5204, longitude: 73.8567 },
  { id: "ludhiana", label: "Ludhiana, Punjab", latitude: 30.901, longitude: 75.8573 },
  { id: "indore", label: "Indore, Madhya Pradesh", latitude: 22.7196, longitude: 75.8577 },
  { id: "karnal", label: "Karnal, Haryana", latitude: 29.6857, longitude: 76.9905 },
  { id: "coimbatore", label: "Coimbatore, Tamil Nadu", latitude: 11.0168, longitude: 76.9558 },
];

export const GOVERNMENT_SCHEMES: GovernmentScheme[] = [
  {
    id: "pm-kisan",
    name: "PM-KISAN (Pradhan Mantri Kisan Samman Nidhi)",
    category: "Income Support",
    badgeText: "Direct Benefit",
    benefitSummary:
      "Provides Rs. 6,000 per year in three equal installments directly to eligible landholding farmer bank accounts.",
    eligibility: "Cultivable landholding farmer families verified via state land records and e-KYC.",
    documents: ["Aadhaar Card", "Landholding Record (RoR)", "Aadhaar-linked Bank Account"],
    officialUrl: "https://pmkisan.gov.in/",
  },
  {
    id: "pmfby",
    name: "Pradhan Mantri Fasal Bima Yojana (PMFBY)",
    category: "Crop Insurance",
    badgeText: "Risk Protection",
    benefitSummary:
      "Subsidized crop insurance protecting against non-preventable natural risks (drought, flood, hailstorm, post-harvest losses).",
    eligibility: "Loanee and non-loanee farmers cultivating notified crops in notified areas.",
    documents: ["Aadhaar Card", "Sowing Certificate", "Land Record / Tenancy Proof", "Bank Passbook"],
    officialUrl: "https://pmfby.gov.in/",
  },
  {
    id: "shc",
    name: "Soil Health Card (SHC) Scheme",
    category: "Soil & Inputs",
    badgeText: "Soil Testing",
    benefitSummary:
      "Delivers plot-wise soil nutrient status (N, P, K, pH, micronutrients) and fertilizer dosage guidance every cycle.",
    eligibility: "All agricultural landholders; samples tested via state soil laboratories.",
    documents: ["Farmer ID / Aadhaar", "Plot Survey Number"],
    officialUrl: "https://soilhealth.dac.gov.in/",
  },
  {
    id: "kcc",
    name: "Kisan Credit Card (KCC)",
    category: "Credit & Market",
    badgeText: "Low-Interest Credit",
    benefitSummary:
      "Short-term crop loans and working capital at subsidized interest rates with timely repayment subvention.",
    eligibility: "Owner cultivators, tenant farmers, sharecroppers, and allied agri-workers.",
    documents: ["KYC Documents", "Land Possession Proof", "Crop Pattern Declaration"],
    officialUrl: "https://www.myscheme.gov.in/schemes/kcc",
  },
  {
    id: "pmksy",
    name: "PMKSY — Per Drop More Crop (Micro-Irrigation)",
    category: "Irrigation",
    badgeText: "Drip & Sprinkler",
    benefitSummary:
      "Capital subsidy support for installing drip and sprinkler irrigation systems to conserve water and boost yield.",
    eligibility: "Farmers registered on state horticulture/agriculture micro-irrigation portals.",
    documents: ["Aadhaar", "7/12 or Land Extract", "Water Source Proof", "Bank Details"],
    officialUrl: "https://pmksy.gov.in/",
  },
  {
    id: "enam",
    name: "e-NAM (National Agriculture Market)",
    category: "Credit & Market",
    badgeText: "Digital Mandi",
    benefitSummary:
      "Pan-India electronic trading portal connecting APMC mandis for transparent price discovery and direct digital settlement.",
    eligibility: "Registered farmers and FPOs selling graded produce through integrated APMC mandis.",
    documents: ["Aadhaar / Voter ID", "Bank Passbook (IFSC)", "Mandi Registration ID"],
    officialUrl: "https://www.enam.gov.in/",
  },
];

export const MARKET_PRICES_REFERENCE: MarketPriceRow[] = [
  {
    id: "wheat-ludhiana",
    crop: "Wheat",
    variety: "HD-2967 / Lokwan",
    mandi: "Khanna APMC",
    state: "Punjab",
    season: "RABI",
    minPriceInr: 2275,
    maxPriceInr: 2490,
    modalPriceInr: 2385,
    mspInr: 2275,
    trend: "UP",
  },
  {
    id: "rice-karnal",
    crop: "Paddy (Rice)",
    variety: "Basmati 1121 / Common",
    mandi: "Karnal Mandi",
    state: "Haryana",
    season: "KHARIF",
    minPriceInr: 2300,
    maxPriceInr: 3650,
    modalPriceInr: 3120,
    mspInr: 2300,
    trend: "STEADY",
  },
  {
    id: "maize-indore",
    crop: "Maize",
    variety: "Yellow Hybrid",
    mandi: "Indore APMC",
    state: "Madhya Pradesh",
    season: "KHARIF",
    minPriceInr: 2080,
    maxPriceInr: 2340,
    modalPriceInr: 2215,
    mspInr: 2225,
    trend: "UP",
  },
  {
    id: "soybean-indore",
    crop: "Soybean",
    variety: "JS-9560 Yellow",
    mandi: "Ujjain / Indore",
    state: "Madhya Pradesh",
    season: "KHARIF",
    minPriceInr: 4450,
    maxPriceInr: 4920,
    modalPriceInr: 4760,
    mspInr: 4892,
    trend: "STEADY",
  },
  {
    id: "cotton-akola",
    crop: "Cotton",
    variety: "Medium Staple",
    mandi: "Akola APMC",
    state: "Maharashtra",
    season: "KHARIF",
    minPriceInr: 6850,
    maxPriceInr: 7450,
    modalPriceInr: 7180,
    mspInr: 7121,
    trend: "UP",
  },
  {
    id: "tomato-nashik",
    crop: "Tomato",
    variety: "Hybrid Vaishali",
    mandi: "Pimpalgaon Baswant",
    state: "Maharashtra",
    season: "ZAID",
    minPriceInr: 1100,
    maxPriceInr: 1950,
    modalPriceInr: 1580,
    mspInr: null,
    trend: "DOWN",
  },
  {
    id: "onion-lasalgaon",
    crop: "Onion",
    variety: "Red Garwa",
    mandi: "Lasalgaon APMC",
    state: "Maharashtra",
    season: "RABI",
    minPriceInr: 1650,
    maxPriceInr: 2650,
    modalPriceInr: 2150,
    mspInr: null,
    trend: "UP",
  },
  {
    id: "mustard-kota",
    crop: "Mustard",
    variety: "Black / Bold",
    mandi: "Kota APMC",
    state: "Rajasthan",
    season: "RABI",
    minPriceInr: 5400,
    maxPriceInr: 5980,
    modalPriceInr: 5720,
    mspInr: 5650,
    trend: "STEADY",
  },
];

export const FERTILIZER_STAGE_GUIDES: FertilizerStageGuide[] = [
  {
    stage: "Basal (Sowing)",
    focusNutrients: "Phosphorus (P) + Potash (K) + 30% Nitrogen + Organic Compost",
    recommendedInputs: "DAP / SSP + MOP + well-decomposed FYM / Vermicompost",
    guidance:
      "Incorporate P and K near the root zone at sowing so early root development is strong. Avoid over-applying Urea before germination.",
  },
  {
    stage: "Vegetative Growth",
    focusNutrients: "Nitrogen (N) top-dressing + Micronutrients (Zn / B if deficient)",
    recommendedInputs: "Neem-coated Urea in split doses",
    guidance:
      "Apply split Nitrogen after light irrigation or rainfall to reduce volatilization losses. Watch leaf greenness before adding extra N.",
  },
  {
    stage: "Flowering / Booting",
    focusNutrients: "Balanced N-P-K + Boron / Magnesium foliar support",
    recommendedInputs: "NPK 19:19:19 or targeted Potassium booster",
    guidance:
      "Support pollen viability and flower retention; avoid heavy Nitrogen spikes that promote excessive leafy growth over flowering.",
  },
  {
    stage: "Fruiting / Grain Fill",
    focusNutrients: "Potassium (K) + Calcium + Moisture consistency",
    recommendedInputs: "SOP (0:0:50) or Potassium Nitrate foliar",
    guidance:
      "Potassium improves grain weight, fruit firmness, and drought tolerance. Stop Nitrogen top-dressing prior to maturity.",
  },
];

export const FALLBACK_CROPS_PREVIEW = [
  {
    id: 1,
    cropName: "Rice",
    category: "Cereal",
    typicalSeason: "KHARIF",
    typicalDurationDays: 120,
  },
  {
    id: 2,
    cropName: "Wheat",
    category: "Cereal",
    typicalSeason: "RABI",
    typicalDurationDays: 135,
  },
  {
    id: 3,
    cropName: "Maize",
    category: "Cereal",
    typicalSeason: "KHARIF",
    typicalDurationDays: 105,
  },
  {
    id: 4,
    cropName: "Tomato",
    category: "Vegetable",
    typicalSeason: "ZAID",
    typicalDurationDays: 90,
  },
  {
    id: 5,
    cropName: "Cotton",
    category: "Fiber",
    typicalSeason: "KHARIF",
    typicalDurationDays: 165,
  },
];

export const FALLBACK_PEST_GUIDES = [
  {
    id: 1,
    entryType: "DISEASE" as const,
    name: "Rice Leaf Blast",
    affectedCrops: "Rice",
    symptoms: "Spindle-shaped necrotic lesions with gray centers on leaves.",
    preventiveMeasures: "Use resistant varieties, balanced nitrogen, and avoid dense planting.",
    correctiveMeasures: "Consult local extension officer for labeled fungicide timing.",
    severityLevel: "HIGH",
  },
  {
    id: 2,
    entryType: "DISEASE" as const,
    name: "Tomato Late Blight",
    affectedCrops: "Tomato",
    symptoms: "Dark water-soaked lesions on leaves and stems during humid weather.",
    preventiveMeasures:
      "Ensure air circulation, avoid overhead watering at dusk, remove infected debris.",
    correctiveMeasures: "Isolate affected plants and apply recommended copper/blight control.",
    severityLevel: "HIGH",
  },
  {
    id: 3,
    entryType: "PEST" as const,
    name: "Aphids",
    affectedCrops: "Wheat, Cotton, Tomato",
    symptoms: "Curling leaves, sticky honeydew, stunted young shoots.",
    preventiveMeasures: "Encourage natural predators (ladybugs), remove weed hosts.",
    correctiveMeasures: "Use neem-based spray or threshold-based pest control.",
    severityLevel: "MEDIUM",
  },
];

export const SUPPORT_FAQS: SupportFaq[] = [
  {
    id: "faq-weather",
    category: "Weather & AI",
    question: "How does Weather Updates work for my farm plots?",
    answer:
      "When signed in as a farmer, the backend fetches live 7-day forecasts from Open-Meteo using your plot or profile coordinates, caches snapshots in MySQL, and triggers Heavy Rain, Dry Spell, or Heatwave alerts automatically.",
  },
  {
    id: "faq-soil-null",
    category: "Soil & Fertilizer",
    question: "Why should I leave unmeasured soil values blank instead of entering 0?",
    answer:
      "Our soil module preserves unmeasured nutrients as NULL (Not measured) instead of 0 kg/ha, preventing false fertilizer deficiency warnings and keeping trend comparisons accurate.",
  },
  {
    id: "faq-ai-fallback",
    category: "Weather & AI",
    question: "What does 'rules-crop-fallback-v1' or 'FALLBACK' mean in AI Recommendations?",
    answer:
      "If a trained scikit-learn dataset artifact is unavailable or the Python ML service is temporarily offline, the system activates transparent rules-based guidance and labels it clearly instead of fabricating ML confidence scores.",
  },
  {
    id: "faq-monitoring",
    category: "Crops & Monitoring",
    question: "Does uploading a crop photo automatically diagnose plant diseases?",
    answer:
      "No. Field Monitoring lets you record structured observations, securely archive private photos (magic-byte validated, <= 5 MB), and consult the Disease & Pest Knowledge Base without fake CV predictions.",
  },
  {
    id: "faq-reports",
    category: "Platform & Account",
    question: "How do scheduled farming reminders and CSV exports stay reliable?",
    answer:
      "Scheduled irrigation and harvest reminders run in UTC with deterministic deduplication keys so no duplicate alerts are created, and CSV exports sanitize formula characters before download.",
  },
];

export const HELPLINE_DIRECTORY = [
  {
    title: "Kisan Call Centre (Toll-Free)",
    contact: "1800-180-1551",
    hours: "6:00 AM – 10:00 PM (All Days, 22 Local Languages)",
    notes: "Government agricultural extension hotline for crop, pest, and scheme guidance.",
  },
  {
    title: "PM-KISAN & Beneficiary Helpline",
    contact: "155261 / 011-24300606",
    hours: "Working Days (9:30 AM – 6:00 PM IST)",
    notes: "Installment status, Aadhaar e-KYC, and bank seeding support.",
  },
  {
    title: "Crop Insurance (PMFBY) Helpline",
    contact: "14447",
    hours: "24x7 National Helpline",
    notes: "Report localized crop loss within 72 hours of hailstorm, flood, or inundation.",
  },
];

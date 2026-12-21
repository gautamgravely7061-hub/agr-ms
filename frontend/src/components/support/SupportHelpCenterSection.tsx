import { useEffect, useState, type FormEvent } from "react";
import { Link } from "react-router-dom";
import {
  HELPLINE_DIRECTORY,
  SUPPORT_FAQS,
} from "../../data/farmerSupportData";
import { useToast } from "../../context/ToastContext";
import {
  Button,
  Card,
  SelectInput,
  StatusBadge,
  TextArea,
  TextInput,
} from "../ui";

interface LocalSupportTicket {
  id: string;
  topic: string;
  district: string;
  message: string;
  createdAt: string;
}

const STORAGE_KEY = "agrms_support_inquiries";

interface SupportHelpCenterSectionProps {
  isFarmer: boolean;
}

export function SupportHelpCenterSection({
  isFarmer,
}: SupportHelpCenterSectionProps) {
  const { showToast } = useToast();
  const [faqQuery, setFaqQuery] = useState("");
  const [openFaqId, setOpenFaqId] = useState<string | null>(SUPPORT_FAQS[0].id);

  const [topic, setTopic] = useState("Crop & Pest Guidance");
  const [district, setDistrict] = useState("");
  const [message, setMessage] = useState("");
  const [formError, setFormError] = useState<string | null>(null);
  const [tickets, setTickets] = useState<LocalSupportTicket[]>([]);

  useEffect(() => {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (raw) {
        setTickets(JSON.parse(raw) as LocalSupportTicket[]);
      }
    } catch {
      // Ignore storage parsing errors
    }
  }, []);

  const filteredFaqs = SUPPORT_FAQS.filter((faq) => {
    const q = faqQuery.trim().toLowerCase();
    if (!q) return true;
    return (
      faq.question.toLowerCase().includes(q) ||
      faq.answer.toLowerCase().includes(q) ||
      faq.category.toLowerCase().includes(q)
    );
  });

  const handleSubmitTicket = (e: FormEvent) => {
    e.preventDefault();
    if (message.trim().length < 10) {
      setFormError("Please enter at least 10 characters describing your question.");
      return;
    }
    setFormError(null);
    const created: LocalSupportTicket = {
      id: `SUP-${Math.floor(100000 + Math.random() * 900000)}`,
      topic,
      district: district.trim() || "Not specified",
      message: message.trim(),
      createdAt: new Date().toLocaleString(),
    };
    const next = [created, ...tickets].slice(0, 5);
    setTickets(next);
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
    } catch {
      // Optional local persistence
    }
    setMessage("");
    showToast({
      variant: "success",
      title: `Support Reference ${created.id} Saved`,
      message: "Keep this reference when calling Kisan Call Centre or contacting your admin.",
    });
  };

  return (
    <Card
      title="Farmer Help Center & Helplines"
      subtitle="Verified national toll-free helplines, platform FAQs, and a structured support note builder."
      action={
        isFarmer ? (
          <Link to="/farmer/reports" className="ui-btn ui-btn-secondary">
            View Alerts &amp; Reminders
          </Link>
        ) : undefined
      }
    >
      <div className="form-stack">
        <div className="grid-cards">
          {HELPLINE_DIRECTORY.map((line) => (
            <div key={line.title} className="support-subcard">
              <div className="row-gap" style={{ justifyContent: "space-between" }}>
                <strong>{line.title}</strong>
                <StatusBadge tone="success">{line.contact}</StatusBadge>
              </div>
              <p style={{ margin: "0.35rem 0 0.2rem", fontSize: "0.84rem", fontWeight: 600 }}>
                Hours: {line.hours}
              </p>
              <p className="muted" style={{ margin: 0, fontSize: "0.84rem" }}>
                {line.notes}
              </p>
            </div>
          ))}
        </div>

        <div className="form-stack">
          <TextInput
            label="Search Help Center FAQs"
            placeholder="Search weather, soil zero vs null, AI fallback, reminders..."
            value={faqQuery}
            onChange={(e) => setFaqQuery(e.target.value)}
          />

          <div className="form-stack" style={{ gap: "0.6rem" }}>
            {filteredFaqs.map((faq) => {
              const isOpen = openFaqId === faq.id;
              return (
                <div key={faq.id} className="support-faq-item">
                  <button
                    type="button"
                    className="support-faq-trigger"
                    aria-expanded={isOpen}
                    onClick={() => setOpenFaqId(isOpen ? null : faq.id)}
                  >
                    <span>
                      <StatusBadge tone="neutral">{faq.category}</StatusBadge>{" "}
                      <span style={{ marginLeft: "0.4rem" }}>{faq.question}</span>
                    </span>
                    <span aria-hidden="true">{isOpen ? "−" : "+"}</span>
                  </button>
                  {isOpen && <div className="support-faq-answer">{faq.answer}</div>}
                </div>
              );
            })}
          </div>
        </div>

        <form onSubmit={handleSubmitTicket} className="support-subcard form-stack">
          <div className="row-gap" style={{ justifyContent: "space-between" }}>
            <strong>Draft a Support Question / Field Note</strong>
            <StatusBadge tone="neutral">Saved Locally in Browser</StatusBadge>
          </div>

          <div className="form-grid">
            <SelectInput
              label="Support Topic"
              value={topic}
              onChange={(e) => setTopic(e.target.value)}
              options={[
                { value: "Crop & Pest Guidance", label: "Crop & Pest Guidance" },
                { value: "Soil & Fertilizer Lab Query", label: "Soil & Fertilizer Lab Query" },
                { value: "Weather Alert Assistance", label: "Weather Alert Assistance" },
                { value: "Government Scheme Eligibility", label: "Government Scheme Eligibility" },
                { value: "Account & App Help", label: "Account & App Help" },
              ]}
            />
            <TextInput
              label="District / Village (Optional)"
              placeholder="e.g. Nashik, Maharashtra"
              value={district}
              onChange={(e) => setDistrict(e.target.value)}
            />
          </div>

          <TextArea
            label="Describe Your Question or Issue"
            rows={3}
            placeholder="Example: Tomato leaves showing dark spots after heavy rain; need preventive steps..."
            value={message}
            onChange={(e) => setMessage(e.target.value)}
            error={formError ?? undefined}
            required
          />

          <div className="row-gap">
            <Button type="submit">Save Support Reference Note</Button>
          </div>

          {tickets.length > 0 && (
            <div className="form-stack" style={{ gap: "0.5rem", marginTop: "0.4rem" }}>
              <div className="ui-field-label">Recent Support Notes</div>
              {tickets.map((t) => (
                <div key={t.id} className="ui-card" style={{ padding: "0.75rem" }}>
                  <div className="row-gap" style={{ justifyContent: "space-between" }}>
                    <strong>
                      {t.id} — {t.topic}
                    </strong>
                    <span className="muted" style={{ fontSize: "0.8rem" }}>
                      {t.district} • {t.createdAt}
                    </span>
                  </div>
                  <p className="muted" style={{ margin: "0.3rem 0 0", fontSize: "0.86rem" }}>
                    {t.message}
                  </p>
                </div>
              ))}
            </div>
          )}
        </form>
      </div>
    </Card>
  );
}

import type { ReactNode } from "react";
import { Button } from "./Button";

export type BadgeTone = "primary" | "success" | "warning" | "error" | "neutral";

export function StatusBadge({
  tone = "neutral",
  children,
}: {
  tone?: BadgeTone;
  children: ReactNode;
}) {
  return <span className={`ui-badge ui-badge-${tone}`}>{children}</span>;
}

export function LoadingState({ message = "Loading..." }: { message?: string }) {
  return (
    <div className="ui-state-box" role="status" aria-live="polite">
      <p className="muted">{message}</p>
    </div>
  );
}

export function EmptyState({
  title,
  description,
  action,
}: {
  title: string;
  description: string;
  action?: ReactNode;
}) {
  return (
    <div className="ui-state-box">
      <h3>{title}</h3>
      <p className="muted">{description}</p>
      {action && <div style={{ marginTop: "0.9rem" }}>{action}</div>}
    </div>
  );
}

export function ErrorState({
  message,
  onRetry,
}: {
  message: string;
  onRetry?: () => void;
}) {
  return (
    <div className="ui-alert ui-alert-error" role="alert">
      <p style={{ margin: 0 }}>{message}</p>
      {onRetry && (
        <div style={{ marginTop: "0.65rem" }}>
          <Button variant="secondary" onClick={onRetry}>
            Try Again
          </Button>
        </div>
      )}
    </div>
  );
}

import { usePwa } from "../../context/PwaContext";
import { Button, StatusBadge } from "../ui";

export function ConnectionStatusBadge() {
  const { isOnline } = usePwa();
  return (
    <StatusBadge tone={isOnline ? "success" : "warning"}>
      <span
        className={`conn-dot ${isOnline ? "online" : "offline"}`}
        aria-hidden="true"
      />
      {isOnline ? "Online" : "Offline"}
    </StatusBadge>
  );
}

export function PwaBanners() {
  const {
    isOnline,
    isStandalone,
    canInstall,
    isSecureContext,
    installDismissed,
    installHelpOpen,
    updateAvailable,
    promptInstall,
    dismissInstallBanner,
    setInstallHelpOpen,
    applyUpdate,
  } = usePwa();

  return (
    <div className="pwa-banner-stack" aria-live="polite">
      {!isOnline && (
        <div className="pwa-banner pwa-banner-offline" role="status">
          <div>
            <strong>You are offline.</strong> Static AgriSmart screens remain
            viewable; live farm sync and AI crop predictions resume automatically
            once internet returns.
          </div>
        </div>
      )}

      {updateAvailable && (
        <div className="pwa-banner pwa-banner-update" role="status">
          <div>
            <strong>New AgriSmart update available.</strong> Reload safely to
            apply the latest improvements.
          </div>
          <Button variant="gold" onClick={applyUpdate}>
            Update App
          </Button>
        </div>
      )}

      {canInstall && !installDismissed && (
        <div
          className="pwa-banner pwa-banner-install"
          role="region"
          aria-label="Install AgriSmart App"
        >
          <div className="pwa-install-info">
            <img
              src="/icons/icon-192.png"
              alt="AgriSmart Icon"
              className="pwa-banner-icon"
            />
            <div>
              <strong>Install AgriSmart – Smart Farming</strong>
              <div className="muted" style={{ fontSize: "0.84rem" }}>
                Install on Android or Desktop Chrome for a fast full-screen app
                experience.
              </div>
            </div>
          </div>
          <div className="row-gap">
            <Button variant="primary" onClick={() => void promptInstall()}>
              Install App
            </Button>
            <Button variant="ghost" onClick={dismissInstallBanner}>
              Later
            </Button>
          </div>
        </div>
      )}

      {installHelpOpen && !isStandalone && (
        <div
          className="pwa-banner pwa-banner-install"
          role="region"
          aria-label="AgriSmart Manual Installation Instructions"
        >
          <div style={{ flex: "1 1 260px" }}>
            <strong>How to Install AgriSmart</strong>
            <ul className="support-meta-list" style={{ marginTop: "0.35rem" }}>
              <li>
                <strong>Android Chrome:</strong> Tap the{" "}
                <strong>⋮ menu</strong> (top-right) and choose{" "}
                <strong>Install app</strong> or{" "}
                <strong>Add to Home screen</strong>.
              </li>
              <li>
                <strong>Windows Chrome / Edge:</strong> Click the{" "}
                <strong>Install icon</strong> in the address bar or open{" "}
                <strong>⋮ → Cast, save, and share → Install AgriSmart</strong>.
              </li>
              <li>
                <strong>iPhone / iPad Safari:</strong> Tap{" "}
                <strong>Share</strong> → <strong>Add to Home Screen</strong>.
              </li>
              {!isSecureContext && (
                <li>
                  <strong>HTTPS Note:</strong> Automatic install prompts require{" "}
                  <code>https://</code> in production (or <code>localhost</code>{" "}
                  during local testing).
                </li>
              )}
            </ul>
          </div>
          <Button variant="secondary" onClick={() => setInstallHelpOpen(false)}>
            Close Guide
          </Button>
        </div>
      )}
    </div>
  );
}

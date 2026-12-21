import { useEffect, useId, useState, type ReactNode } from "react";
import { Link, NavLink } from "react-router-dom";
import { MobileBottomNav } from "../components/pwa/MobileBottomNav";
import { ConnectionStatusBadge, PwaBanners } from "../components/pwa/PwaBanners";
import { AgriLogoIcon, Button, CloseIcon, MenuIcon, StatusBadge } from "../components/ui";
import { useAuth } from "../context/AuthContext";
import { usePwa } from "../context/PwaContext";

export function PublicLayout({ children }: { children: ReactNode }) {
  const { session, logout } = useAuth();
  const { isStandalone, canInstall, promptInstall, setInstallHelpOpen } = usePwa();
  const [menuOpen, setMenuOpen] = useState(false);
  const mobileNavId = useId();

  useEffect(() => {
    if (!menuOpen) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") setMenuOpen(false);
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [menuOpen]);

  const closeMenu = () => setMenuOpen(false);

  const handleLogout = async () => {
    closeMenu();
    await logout();
  };

  return (
    <div className={`public-shell ${isStandalone ? "pwa-standalone" : ""}`}>
      <a href="#main-content" className="skip-link">
        Skip to main content
      </a>

      <header className="public-header">
        <div className="public-header-inner">
          <Link to="/" className="brand-link" onClick={closeMenu}>
            <AgriLogoIcon />
            <span className="brand-text-wrap">
              <span className="brand-title">AgriSmart</span>
              <span className="brand-tagline">Agriculture Management System</span>
            </span>
          </Link>

          <div className="row-gap" style={{ gap: "0.5rem" }}>
            <div className="desktop-conn-pill">
              <ConnectionStatusBadge />
            </div>
            <button
              type="button"
              className="public-hamburger-btn"
              aria-label={menuOpen ? "Close navigation menu" : "Open navigation menu"}
              aria-expanded={menuOpen}
              aria-controls={mobileNavId}
              onClick={() => setMenuOpen((prev) => !prev)}
            >
              {menuOpen ? <CloseIcon /> : <MenuIcon />}
            </button>
          </div>

          <nav className="public-nav public-nav-desktop" aria-label="Primary navigation">
            <NavLink to="/" end>
              Home
            </NavLink>
            <NavLink to="/about">About</NavLink>
            <NavLink to="/farmer-support">Farmer Support</NavLink>
            {isStandalone ? (
              <StatusBadge tone="success">Installed App</StatusBadge>
            ) : canInstall ? (
              <Button
                variant="gold"
                className="nav-install-btn"
                onClick={() => void promptInstall()}
              >
                Install App
              </Button>
            ) : (
              <Button
                variant="ghost"
                className="nav-logout-btn"
                onClick={() => setInstallHelpOpen(true)}
              >
                Install Guide
              </Button>
            )}
            {!session ? (
              <>
                <NavLink to="/login">Farmer Login</NavLink>
                <NavLink to="/register" className="nav-cta-pill">
                  Register
                </NavLink>
                <NavLink to="/admin/login">Admin Login</NavLink>
              </>
            ) : (
              <>
                <NavLink
                  to={
                    session.user.role === "ADMIN"
                      ? "/admin"
                      : "/farmer/dashboard"
                  }
                  className="nav-cta-pill"
                >
                  Open Workspace
                </NavLink>
                <Button
                  variant="ghost"
                  className="nav-logout-btn"
                  onClick={() => void handleLogout()}
                >
                  Logout
                </Button>
              </>
            )}
          </nav>
        </div>

        {menuOpen && (
          <>
            <div
              className="public-nav-backdrop"
              onClick={closeMenu}
              aria-hidden="true"
            />
            <nav
              id={mobileNavId}
              className="public-nav-mobile"
              aria-label="Mobile navigation"
            >
              <div style={{ marginBottom: "0.25rem" }}>
                <ConnectionStatusBadge />
              </div>
              <NavLink to="/" end onClick={closeMenu}>
                Home
              </NavLink>
              <NavLink to="/about" onClick={closeMenu}>
                About
              </NavLink>
              <NavLink to="/farmer-support" onClick={closeMenu}>
                Farmer Support
              </NavLink>
              {isStandalone ? (
                <StatusBadge tone="success">AgriSmart Installed</StatusBadge>
              ) : canInstall ? (
                <Button
                  variant="gold"
                  className="nav-mobile-logout"
                  onClick={() => {
                    closeMenu();
                    void promptInstall();
                  }}
                >
                  Install AgriSmart App
                </Button>
              ) : (
                <Button
                  variant="secondary"
                  className="nav-mobile-logout"
                  onClick={() => {
                    closeMenu();
                    setInstallHelpOpen(true);
                  }}
                >
                  How to Install App
                </Button>
              )}
              {!session ? (
                <>
                  <NavLink to="/login" onClick={closeMenu}>
                    Farmer Login
                  </NavLink>
                  <NavLink
                    to="/register"
                    className="nav-cta-pill"
                    onClick={closeMenu}
                  >
                    Register Farmer Account
                  </NavLink>
                  <NavLink to="/admin/login" onClick={closeMenu}>
                    Admin Login
                  </NavLink>
                </>
              ) : (
                <>
                  <NavLink
                    to={
                      session.user.role === "ADMIN"
                        ? "/admin"
                        : "/farmer/dashboard"
                    }
                    className="nav-cta-pill"
                    onClick={closeMenu}
                  >
                    Open Workspace
                  </NavLink>
                  <Button
                    variant="ghost"
                    className="nav-logout-btn nav-mobile-logout"
                    onClick={() => void handleLogout()}
                  >
                    Logout
                  </Button>
                </>
              )}
            </nav>
          </>
        )}
      </header>

      <main id="main-content" className="public-main page-fade-in">
        <PwaBanners />
        {children}
      </main>

      {!isStandalone && (
        <footer className="public-footer">
          <div className="public-footer-inner">
            <div>
              <strong>AgriSmart — Agriculture Management System</strong> —
              Climate resilience, soil intelligence, and transparent crop
              advisory.
            </div>
            <div className="public-footer-links">
              <Link to="/">Home</Link>
              <Link to="/about">About</Link>
              <Link to="/farmer-support">Farmer Support</Link>
              <Link to="/schemes">Govt Schemes</Link>
              {!session ? (
                <>
                  <Link to="/login">Farmer Login</Link>
                  <Link to="/register">Register</Link>
                </>
              ) : (
                <Link
                  to={
                    session.user.role === "ADMIN"
                      ? "/admin"
                      : "/farmer/dashboard"
                  }
                >
                  Workspace
                </Link>
              )}
            </div>
          </div>
        </footer>
      )}

      <MobileBottomNav />
    </div>
  );
}

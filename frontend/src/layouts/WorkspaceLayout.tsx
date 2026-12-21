import { useEffect, useState, type ReactNode } from "react";
import { Link, NavLink, useNavigate } from "react-router-dom";
import { MobileBottomNav } from "../components/pwa/MobileBottomNav";
import { ConnectionStatusBadge, PwaBanners } from "../components/pwa/PwaBanners";
import {
  AgriLogoIcon,
  AiSparkIcon,
  AlertBellIcon,
  Button,
  CloseIcon,
  CropIcon,
  MenuIcon,
  SoilIcon,
  StatusBadge,
  SupportIcon,
  WeatherIcon,
} from "../components/ui";
import { useAuth } from "../context/AuthContext";
import { usePwa } from "../context/PwaContext";

interface NavItem {
  to: string;
  label: string;
  icon: ReactNode;
  soon?: boolean;
}

const FARMER_NAV: NavItem[] = [
  { to: "/farmer/dashboard", label: "Dashboard", icon: <CropIcon width={18} height={18} /> },
  { to: "/farmer/plots", label: "My Farm Plots", icon: <SoilIcon width={18} height={18} /> },
  { to: "/farmer/crops", label: "Crop Management", icon: <CropIcon width={18} height={18} /> },
  { to: "/farmer/soil", label: "Soil Health", icon: <SoilIcon width={18} height={18} /> },
  { to: "/farmer/irrigation", label: "Irrigation Management", icon: <WeatherIcon width={18} height={18} /> },
  { to: "/farmer/weather", label: "Weather & Climate", icon: <WeatherIcon width={18} height={18} /> },
  { to: "/farmer/recommendations", label: "Smart Crop & AI", icon: <AiSparkIcon width={18} height={18} /> },
  { to: "/farmer/monitoring", label: "Crop Monitoring", icon: <SupportIcon width={18} height={18} /> },
  { to: "/farmer/reports", label: "Reports & Alerts", icon: <AlertBellIcon width={18} height={18} /> },
  { to: "/farmer/profile", label: "My Profile", icon: <SoilIcon width={18} height={18} /> },
  { to: "/farmer-support?section=schemes", label: "Govt Schemes", icon: <SupportIcon width={18} height={18} /> },
  { to: "/about", label: "About AgriSmart", icon: <SupportIcon width={18} height={18} /> },
];

const ADMIN_NAV: NavItem[] = [
  { to: "/admin", label: "Admin Overview", icon: <SupportIcon width={18} height={18} /> },
  { to: "/admin/farmers", label: "Farmers", icon: <CropIcon width={18} height={18} /> },
  { to: "/admin/reference-data", label: "Reference Catalogs", icon: <SoilIcon width={18} height={18} /> },
  { to: "/admin/recommendations", label: "AI Audit Log", icon: <AiSparkIcon width={18} height={18} /> },
];

export function WorkspaceLayout({
  title,
  children,
}: {
  title: string;
  children: ReactNode;
}) {
  const { session, logout } = useAuth();
  const { isStandalone, canInstall, promptInstall, setInstallHelpOpen } = usePwa();
  const navigate = useNavigate();
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const navItems = session?.user.role === "ADMIN" ? ADMIN_NAV : FARMER_NAV;

  useEffect(() => {
    if (!sidebarOpen) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") setSidebarOpen(false);
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [sidebarOpen]);

  const handleLogout = async () => {
    await logout();
    navigate(session?.user.role === "ADMIN" ? "/admin/login" : "/login");
  };

  return (
    <div className={`workspace-shell ${isStandalone ? "pwa-standalone" : ""}`}>
      <a href="#workspace-main" className="skip-link">
        Skip to workspace content
      </a>

      <div
        className={`sidebar-backdrop ${sidebarOpen ? "open" : ""}`}
        onClick={() => setSidebarOpen(false)}
        aria-hidden="true"
      />

      <aside
        className={`workspace-sidebar ${sidebarOpen ? "open" : ""}`}
        aria-label="Workspace sidebar"
      >
        <div className="sidebar-brand-card">
          <Link
            to="/"
            className="brand-link"
            onClick={() => setSidebarOpen(false)}
          >
            <AgriLogoIcon />
            <span className="brand-text-wrap">
              <span className="brand-title">AgriSmart MS</span>
              <span className="brand-tagline">Smart Agriculture</span>
            </span>
          </Link>
          <button
            type="button"
            className="sidebar-close-btn"
            aria-label="Close workspace navigation"
            onClick={() => setSidebarOpen(false)}
          >
            <CloseIcon width={20} height={20} />
          </button>
        </div>

        <nav className="workspace-nav" aria-label="Workspace navigation">
          {navItems.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.to === "/admin"}
              onClick={() => setSidebarOpen(false)}
              className={({ isActive }) =>
                `workspace-nav-link ${isActive ? "active" : ""}`
              }
            >
              <span className="workspace-nav-item-label">
                <span className="workspace-nav-icon" aria-hidden="true">
                  {item.icon}
                </span>
                <span>{item.label}</span>
              </span>
              {item.soon && <span className="nav-soon-tag">Next</span>}
            </NavLink>
          ))}
        </nav>

        <div className="sidebar-footer-note">
          Role-based UI guards only; server enforces API security.
        </div>
      </aside>

      <div className="workspace-main-wrap">
        <header className="workspace-topbar">
          <div className="workspace-topbar-left">
            <Button
              variant="secondary"
              className="mobile-menu-btn"
              aria-label="Toggle navigation menu"
              aria-expanded={sidebarOpen}
              onClick={() => setSidebarOpen((prev) => !prev)}
            >
              <MenuIcon width={20} height={20} />
              <span>Menu</span>
            </Button>
            <h1 className="workspace-topbar-title">{title}</h1>
          </div>

          <div className="workspace-topbar-right">
            <ConnectionStatusBadge />
            {isStandalone ? (
              <StatusBadge tone="success">App Mode</StatusBadge>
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
                variant="secondary"
                className="nav-install-btn"
                onClick={() => setInstallHelpOpen(true)}
              >
                Install Guide
              </Button>
            )}
            {session && (
              <>
                <StatusBadge tone="primary">{session.user.role}</StatusBadge>
                <span className="workspace-user-name">
                  {session.user.fullName}
                </span>
              </>
            )}
            <Button variant="secondary" onClick={() => void handleLogout()}>
              Logout
            </Button>
          </div>
        </header>

        <main id="workspace-main" className="workspace-content page-fade-in">
          <PwaBanners />
          {children}
        </main>
      </div>
      <MobileBottomNav />
    </div>
  );
}

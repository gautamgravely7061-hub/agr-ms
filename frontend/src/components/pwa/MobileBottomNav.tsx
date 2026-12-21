import type { ReactNode } from "react";
import { NavLink } from "react-router-dom";
import { useAuth } from "../../context/AuthContext";
import {
  AiSparkIcon,
  CropIcon,
  SoilIcon,
  SupportIcon,
  WeatherIcon,
} from "../ui";

interface BottomNavItem {
  to: string;
  label: string;
  end?: boolean;
  icon: ReactNode;
}

const FARMER_BOTTOM_NAV: BottomNavItem[] = [
  { to: "/farmer/dashboard", label: "Home", icon: <CropIcon width={20} height={20} /> },
  { to: "/farmer/plots", label: "Plots", icon: <SoilIcon width={20} height={20} /> },
  { to: "/farmer/crops", label: "Crops", icon: <CropIcon width={20} height={20} /> },
  { to: "/farmer/recommendations", label: "Smart AI", icon: <AiSparkIcon width={20} height={20} /> },
  { to: "/farmer/irrigation", label: "Water", icon: <WeatherIcon width={20} height={20} /> },
];

const ADMIN_BOTTOM_NAV: BottomNavItem[] = [
  { to: "/admin", label: "Overview", end: true, icon: <SupportIcon width={20} height={20} /> },
  { to: "/admin/farmers", label: "Farmers", icon: <CropIcon width={20} height={20} /> },
  { to: "/admin/reference-data", label: "Catalogs", icon: <SoilIcon width={20} height={20} /> },
  { to: "/admin/recommendations", label: "AI Log", icon: <AiSparkIcon width={20} height={20} /> },
  { to: "/farmer-support", label: "Support", icon: <WeatherIcon width={20} height={20} /> },
];

const PUBLIC_BOTTOM_NAV: BottomNavItem[] = [
  { to: "/", label: "Home", end: true, icon: <CropIcon width={20} height={20} /> },
  { to: "/about", label: "About", icon: <SoilIcon width={20} height={20} /> },
  { to: "/farmer-support", label: "Support", icon: <SupportIcon width={20} height={20} /> },
  { to: "/login", label: "Login", icon: <WeatherIcon width={20} height={20} /> },
  { to: "/register", label: "Register", icon: <AiSparkIcon width={20} height={20} /> },
];

export function MobileBottomNav() {
  const { session } = useAuth();

  const items =
    session?.user.role === "ADMIN"
      ? ADMIN_BOTTOM_NAV
      : session?.user.role === "FARMER"
        ? FARMER_BOTTOM_NAV
        : PUBLIC_BOTTOM_NAV;

  return (
    <nav className="mobile-bottom-nav" aria-label="Mobile bottom navigation">
      {items.map((item) => (
        <NavLink
          key={item.to}
          to={item.to}
          end={item.end}
          className={({ isActive }) =>
            `mobile-bottom-link ${isActive ? "active" : ""}`
          }
        >
          <span className="mobile-bottom-icon" aria-hidden="true">
            {item.icon}
          </span>
          <span className="mobile-bottom-label">{item.label}</span>
        </NavLink>
      ))}
    </nav>
  );
}

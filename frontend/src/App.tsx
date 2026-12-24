import { lazy, Suspense } from "react";
import { BrowserRouter, Navigate, Route, Routes } from "react-router-dom";
import { ProtectedRoute } from "./components/ProtectedRoute";
import { LoadingState, ToastContainer } from "./components/ui";
import { AuthProvider } from "./context/AuthContext";
import { PwaProvider } from "./context/PwaContext";
import { ToastProvider } from "./context/ToastContext";

const LandingPage = lazy(() =>
  import("./pages/LandingPage").then((m) => ({ default: m.LandingPage }))
);
const AboutPage = lazy(() =>
  import("./pages/AboutPage").then((m) => ({ default: m.AboutPage }))
);
const FarmerSupportCenterPage = lazy(() =>
  import("./pages/FarmerSupportCenterPage").then((m) => ({
    default: m.FarmerSupportCenterPage,
  }))
);
const LoginPage = lazy(() =>
  import("./pages/LoginPage").then((m) => ({ default: m.LoginPage }))
);
const RegisterPage = lazy(() =>
  import("./pages/RegisterPage").then((m) => ({ default: m.RegisterPage }))
);
const ForgotPasswordPage = lazy(() =>
  import("./pages/ForgotPasswordPage").then((m) => ({
    default: m.ForgotPasswordPage,
  }))
);
const ResetPasswordPage = lazy(() =>
  import("./pages/ResetPasswordPage").then((m) => ({
    default: m.ResetPasswordPage,
  }))
);
const FarmerDashboardPage = lazy(() =>
  import("./pages/FarmerDashboardPage").then((m) => ({
    default: m.FarmerDashboardPage,
  }))
);
const FarmerPlotsPage = lazy(() =>
  import("./pages/FarmerPlotsPage").then((m) => ({ default: m.FarmerPlotsPage }))
);
const FarmerIrrigationPage = lazy(() =>
  import("./pages/FarmerIrrigationPage").then((m) => ({
    default: m.FarmerIrrigationPage,
  }))
);
const FarmerCropsPage = lazy(() =>
  import("./pages/FarmerCropsPage").then((m) => ({ default: m.FarmerCropsPage }))
);
const CropDetailPage = lazy(() =>
  import("./pages/CropDetailPage").then((m) => ({ default: m.CropDetailPage }))
);
const FarmerSoilPage = lazy(() =>
  import("./pages/FarmerSoilPage").then((m) => ({ default: m.FarmerSoilPage }))
);
const FarmerMonitoringPage = lazy(() =>
  import("./pages/FarmerMonitoringPage").then((m) => ({
    default: m.FarmerMonitoringPage,
  }))
);
const FarmerWeatherPage = lazy(() =>
  import("./pages/FarmerWeatherPage").then((m) => ({
    default: m.FarmerWeatherPage,
  }))
);
const FarmerRecommendationsPage = lazy(() =>
  import("./pages/FarmerRecommendationsPage").then((m) => ({
    default: m.FarmerRecommendationsPage,
  }))
);
const FarmerReportsAndNotificationsPage = lazy(() =>
  import("./pages/FarmerReportsAndNotificationsPage").then((m) => ({
    default: m.FarmerReportsAndNotificationsPage,
  }))
);
const FarmerProfilePage = lazy(() =>
  import("./pages/FarmerProfilePage").then((m) => ({
    default: m.FarmerProfilePage,
  }))
);
const AdminPortalPage = lazy(() =>
  import("./pages/AdminPortalPage").then((m) => ({ default: m.AdminPortalPage }))
);
const AdminFarmersPage = lazy(() =>
  import("./pages/AdminFarmersPage").then((m) => ({
    default: m.AdminFarmersPage,
  }))
);
const AdminReferenceDataPage = lazy(() =>
  import("./pages/AdminReferenceDataPage").then((m) => ({
    default: m.AdminReferenceDataPage,
  }))
);
const AdminRecommendationsPage = lazy(() =>
  import("./pages/AdminRecommendationsPage").then((m) => ({
    default: m.AdminRecommendationsPage,
  }))
);

export default function App() {
  return (
    <PwaProvider>
      <ToastProvider>
        <AuthProvider>
          <BrowserRouter>
          <Suspense fallback={<LoadingState message="Loading page..." />}>
          <Routes>
            <Route path="/" element={<LandingPage />} />
            <Route path="/about" element={<AboutPage />} />
            <Route path="/farmer-support" element={<FarmerSupportCenterPage />} />
            <Route
              path="/schemes"
              element={<FarmerSupportCenterPage defaultSection="schemes" />}
            />
            <Route path="/login" element={<LoginPage portal="FARMER" />} />
            <Route path="/admin/login" element={<LoginPage portal="ADMIN" />} />
            <Route path="/register" element={<RegisterPage />} />
            <Route path="/forgot-password" element={<ForgotPasswordPage />} />
            <Route path="/reset-password" element={<ResetPasswordPage />} />

            <Route
              path="/farmer/dashboard"
              element={
                <ProtectedRoute allowedRoles={["FARMER"]}>
                  <FarmerDashboardPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/farmer/plots"
              element={
                <ProtectedRoute allowedRoles={["FARMER"]}>
                  <FarmerPlotsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/farmer/irrigation"
              element={
                <ProtectedRoute allowedRoles={["FARMER"]}>
                  <FarmerIrrigationPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/farmer/crops"
              element={
                <ProtectedRoute allowedRoles={["FARMER"]}>
                  <FarmerCropsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/farmer/crops/:cropId"
              element={
                <ProtectedRoute allowedRoles={["FARMER"]}>
                  <CropDetailPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/farmer/soil"
              element={
                <ProtectedRoute allowedRoles={["FARMER"]}>
                  <FarmerSoilPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/farmer/monitoring"
              element={
                <ProtectedRoute allowedRoles={["FARMER"]}>
                  <FarmerMonitoringPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/farmer/weather"
              element={
                <ProtectedRoute allowedRoles={["FARMER"]}>
                  <FarmerWeatherPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/farmer/recommendations"
              element={
                <ProtectedRoute allowedRoles={["FARMER"]}>
                  <FarmerRecommendationsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/farmer/reports"
              element={
                <ProtectedRoute allowedRoles={["FARMER"]}>
                  <FarmerReportsAndNotificationsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/farmer/profile"
              element={
                <ProtectedRoute allowedRoles={["FARMER"]}>
                  <FarmerProfilePage />
                </ProtectedRoute>
              }
            />

            <Route
              path="/admin"
              element={
                <ProtectedRoute allowedRoles={["ADMIN"]}>
                  <AdminPortalPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/admin/farmers"
              element={
                <ProtectedRoute allowedRoles={["ADMIN"]}>
                  <AdminFarmersPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/admin/reference-data"
              element={
                <ProtectedRoute allowedRoles={["ADMIN"]}>
                  <AdminReferenceDataPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/admin/recommendations"
              element={
                <ProtectedRoute allowedRoles={["ADMIN"]}>
                  <AdminRecommendationsPage />
                </ProtectedRoute>
              }
            />

            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
          </Suspense>
          <ToastContainer />
        </BrowserRouter>
      </AuthProvider>
    </ToastProvider>
    </PwaProvider>
  );
}

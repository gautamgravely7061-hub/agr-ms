import { BrowserRouter, Navigate, Route, Routes } from "react-router-dom";
import { ProtectedRoute } from "./components/ProtectedRoute";
import { ToastContainer } from "./components/ui";
import { AuthProvider } from "./context/AuthContext";
import { PwaProvider } from "./context/PwaContext";
import { ToastProvider } from "./context/ToastContext";
import { AdminFarmersPage } from "./pages/AdminFarmersPage";
import { AdminPortalPage } from "./pages/AdminPortalPage";
import { AdminRecommendationsPage } from "./pages/AdminRecommendationsPage";
import { AdminReferenceDataPage } from "./pages/AdminReferenceDataPage";
import { CropDetailPage } from "./pages/CropDetailPage";
import { AboutPage } from "./pages/AboutPage";
import { FarmerCropsPage } from "./pages/FarmerCropsPage";
import { FarmerDashboardPage } from "./pages/FarmerDashboardPage";
import { FarmerIrrigationPage } from "./pages/FarmerIrrigationPage";
import { FarmerMonitoringPage } from "./pages/FarmerMonitoringPage";
import { FarmerPlotsPage } from "./pages/FarmerPlotsPage";
import { FarmerProfilePage } from "./pages/FarmerProfilePage";
import { FarmerRecommendationsPage } from "./pages/FarmerRecommendationsPage";
import { FarmerReportsAndNotificationsPage } from "./pages/FarmerReportsAndNotificationsPage";
import { FarmerSoilPage } from "./pages/FarmerSoilPage";
import { FarmerSupportCenterPage } from "./pages/FarmerSupportCenterPage";
import { FarmerWeatherPage } from "./pages/FarmerWeatherPage";
import { ForgotPasswordPage } from "./pages/ForgotPasswordPage";
import { LandingPage } from "./pages/LandingPage";
import { LoginPage } from "./pages/LoginPage";
import { RegisterPage } from "./pages/RegisterPage";
import { ResetPasswordPage } from "./pages/ResetPasswordPage";

export default function App() {
  return (
    <PwaProvider>
      <ToastProvider>
        <AuthProvider>
          <BrowserRouter>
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
          <ToastContainer />
        </BrowserRouter>
      </AuthProvider>
    </ToastProvider>
    </PwaProvider>
  );
}

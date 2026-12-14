import { Link, Navigate, Route, Routes } from "react-router-dom";
import Navbar from "./components/Navbar.jsx";
import ProtectedRoute from "./components/ProtectedRoute.jsx";
import { useAuth } from "./context/AuthContext.jsx";
import Login from "./pages/Login.jsx";
import Register from "./pages/Register.jsx";
import Doctors from "./pages/Doctors.jsx";
import MyAppointments from "./pages/MyAppointments.jsx";
import PatientProfile from "./pages/PatientProfile.jsx";
import DoctorSchedule from "./pages/DoctorSchedule.jsx";
import AdminDashboard from "./pages/AdminDashboard.jsx";
import { Icon } from "./components/ui.jsx";

const HOME = { PATIENT: "/doctors", DOCTOR: "/schedule", ADMIN: "/admin" };
const guard = (roles, el) => <ProtectedRoute roles={roles}>{el}</ProtectedRoute>;

export default function App() {
  const { user } = useAuth();
  return (
    <>
      <Navbar />
      <main className="container">
        <Routes>
          <Route path="/" element={<Navigate to={user ? HOME[user.role] : "/login"} replace />} />
          <Route path="/login" element={user ? <Navigate to="/" replace /> : <Login />} />
          <Route path="/register" element={user ? <Navigate to="/" replace /> : <Register />} />
          <Route path="/doctors" element={guard(["PATIENT"], <Doctors />)} />
          <Route path="/my-appointments" element={guard(["PATIENT"], <MyAppointments />)} />
          <Route path="/profile" element={guard(["PATIENT"], <PatientProfile />)} />
          <Route path="/schedule" element={guard(["DOCTOR"], <DoctorSchedule />)} />
          <Route path="/admin" element={guard(["ADMIN"], <AdminDashboard />)} />
          <Route path="*" element={<div className="card empty"><div className="ico"><Icon name="compass" size={40} /></div><strong>Page not found</strong><p><Link to="/">Go home</Link></p></div>} />
        </Routes>
      </main>
    </>
  );
}

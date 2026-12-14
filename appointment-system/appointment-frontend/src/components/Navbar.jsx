import { useState } from "react";
import { Link, NavLink, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext.jsx";
import { Avatar, Logo } from "./ui.jsx";

const LINKS = {
  PATIENT: [["/doctors", "Find doctors"], ["/my-appointments", "My appointments"], ["/profile", "My profile"]],
  DOCTOR: [["/schedule", "My schedule"]],
  ADMIN: [["/admin", "Dashboard"]],
};

export default function Navbar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [open, setOpen] = useState(false);
  const close = () => setOpen(false);

  return (
    <header className={`nav ${open ? "open" : ""}`}>
      <div className="nav-inner">
        <Link to="/" className="brand" onClick={close}><Logo /> MediBook</Link>
        <button className="burger" aria-label="Menu" onClick={() => setOpen(!open)}>{open ? "✕" : "☰"}</button>
        <nav className="nav-links">
          {(user ? LINKS[user.role] : [["/login", "Login"], ["/register", "Register"]]).map(([to, label]) => (
            <NavLink key={to} to={to} onClick={close}>{label}</NavLink>
          ))}
        </nav>
        {user && (
          <div className="nav-user">
            <Avatar name={user.name} size={34} />
            <span><strong>{user.name}</strong><br /><span className="muted">{user.role.toLowerCase()}</span></span>
            <button className="btn btn-ghost btn-sm" onClick={() => { logout(); close(); navigate("/login"); }}>Logout</button>
          </div>
        )}
      </div>
    </header>
  );
}

import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import api, { errMsg } from "../api/axios.js";
import { useAuth } from "../context/AuthContext.jsx";
import { useToast } from "../context/ToastContext.jsx";
import AuthShell from "../components/AuthShell.jsx";
import { Icon, PasswordInput } from "../components/ui.jsx";

const blank = { name: "", email: "", password: "", role: "PATIENT", specialization: "", experienceYears: 0, fee: 0 };

export default function Register() {
  const [form, setForm] = useState(blank);
  const [busy, setBusy] = useState(false);
  const [pendingMsg, setPendingMsg] = useState(false);
  const { login } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });
  const isDoctor = form.role === "DOCTOR";

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const body = isDoctor
        ? { ...form, experienceYears: Number(form.experienceYears), fee: Number(form.fee) }
        : { name: form.name, email: form.email, password: form.password, role: "PATIENT" };
      const { data } = await api.post("/auth/register", body);
      if (data.token) { login(data); toast.success("Account created"); navigate("/"); }
      else { setPendingMsg(true); setForm(blank); }
    } catch (err) { toast.error(errMsg(err)); }
    finally { setBusy(false); }
  };

  if (pendingMsg) {
    return (
      <div className="auth"><div className="card empty">
        <div className="ico"><Icon name="clock" size={44} /></div><h2>Waiting for approval</h2>
        <p>Your doctor account was created. An admin must approve it before you can log in.</p>
        <p><Link to="/login">Back to login</Link></p>
      </div></div>
    );
  }

  return (
    <AuthShell title="Create your account" subtitle="Book visits or manage your practice.">
      <form className="stack" onSubmit={submit}>
        <div className="segmented">
          <button type="button" className={!isDoctor ? "on" : ""} onClick={() => setForm({ ...form, role: "PATIENT" })}>I'm a patient</button>
          <button type="button" className={isDoctor ? "on" : ""} onClick={() => setForm({ ...form, role: "DOCTOR" })}>I'm a doctor</button>
        </div>
        <label className="field">Full name<input required value={form.name} onChange={set("name")} /></label>
        <label className="field">Email<input type="email" required value={form.email} onChange={set("email")} /></label>
        <label className="field">Password (min 8 characters)<PasswordInput required minLength={8} value={form.password} onChange={set("password")} /></label>
        {isDoctor && (
          <>
            <label className="field">Specialization<input required placeholder="e.g. Cardiology" value={form.specialization} onChange={set("specialization")} /></label>
            <div className="form-grid">
              <label className="field">Experience (years)<input type="number" min="0" value={form.experienceYears} onChange={set("experienceYears")} /></label>
              <label className="field">Consultation fee (₹)<input type="number" min="0" value={form.fee} onChange={set("fee")} /></label>
            </div>
            <p className="muted">Doctor accounts are reviewed by an admin before they go live.</p>
          </>
        )}
        <button className="btn btn-block" disabled={busy}>{busy ? "Creating…" : "Create account"}</button>
        <p className="muted" style={{ textAlign: "center" }}>Already registered? <Link to="/login">Sign in</Link></p>
      </form>
    </AuthShell>
  );
}

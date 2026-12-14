import { useEffect, useState } from "react";
import api, { errMsg } from "../api/axios.js";
import { useToast } from "../context/ToastContext.jsx";
import { Avatar, Spinner } from "../components/ui.jsx";

const blank = { age: "", gender: "", phone: "", bloodGroup: "", allergies: "", medicalHistory: "" };

export default function PatientProfile() {
  const [form, setForm] = useState(null);
  const [info, setInfo] = useState({ name: "", email: "" });
  const [busy, setBusy] = useState(false);
  const toast = useToast();

  useEffect(() => {
    api.get("/patients/me").then(({ data }) => {
      setInfo({ name: data.name, email: data.email });
      setForm({ ...blank, ...Object.fromEntries(Object.entries(data).filter(([k, v]) => k in blank && v !== null)) });
    }).catch((e) => { toast.error(errMsg(e)); setForm(blank); });
  }, []);

  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  const save = async (e) => {
    e.preventDefault();
    setBusy(true);
    try { await api.put("/patients/me", { ...form, age: form.age === "" ? null : Number(form.age) }); toast.success("Profile saved"); }
    catch (err) { toast.error(errMsg(err)); }
    finally { setBusy(false); }
  };

  if (!form) return <Spinner />;
  return (
    <>
      <div className="page-head"><div className="row"><Avatar name={info.name} size={56} /><div><h1>{info.name}</h1><p className="muted">{info.email}</p></div></div></div>
      <form className="card stack" onSubmit={save}>
        <h2>Personal details</h2>
        <div className="form-grid">
          <label className="field">Age<input type="number" min="0" max="120" value={form.age} onChange={set("age")} /></label>
          <label className="field">Gender
            <select value={form.gender} onChange={set("gender")}><option value="">Select</option><option>Male</option><option>Female</option><option>Other</option></select>
          </label>
          <label className="field">Phone<input value={form.phone} onChange={set("phone")} /></label>
          <label className="field">Blood group<input placeholder="e.g. O+" value={form.bloodGroup} onChange={set("bloodGroup")} /></label>
        </div>
        <h2>Health information</h2>
        <p className="muted">Doctors can see this only for appointments booked with them.</p>
        <label className="field">Allergies<textarea rows="3" value={form.allergies} onChange={set("allergies")} /></label>
        <label className="field">Medical history<textarea rows="5" value={form.medicalHistory} onChange={set("medicalHistory")} /></label>
        <div><button className="btn" disabled={busy}>{busy ? "Saving…" : "Save profile"}</button></div>
      </form>
    </>
  );
}

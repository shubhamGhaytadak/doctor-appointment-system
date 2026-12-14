import { useEffect, useState } from "react";
import api, { errMsg } from "../api/axios.js";
import { useToast } from "../context/ToastContext.jsx";
import { Confirm } from "../components/Modal.jsx";
import usePolling from "../hooks/usePolling.js";
import { Avatar, Empty, Live, PasswordInput, Spinner, Stat } from "../components/ui.jsx";

const empty = { name: "", email: "", password: "", specialization: "", experienceYears: 0, fee: 0 };

export default function AdminDashboard() {
  const [form, setForm] = useState(empty);
  const [report, setReport] = useState(null);
  const [pending, setPending] = useState(null);
  const [toReject, setToReject] = useState(null);
  const [showForm, setShowForm] = useState(false);
  const toast = useToast();

  const load = async (silent) => {
    try {
      setReport((await api.get("/admin/reports")).data);
      setPending((await api.get("/admin/doctors/pending")).data);
    } catch (e) { if (!silent) { toast.error(errMsg(e)); setReport((r) => r ?? []); setPending((p) => p ?? []); } }
  };
  useEffect(() => { load(); }, []);
  usePolling(load);

  const act = async (fn, ok) => {
    try { await fn(); toast.success(ok); } catch (e) { toast.error(errMsg(e)); }
    load();
  };
  const submit = async (e) => {
    e.preventDefault();
    await act(() => api.post("/admin/doctors", { ...form, experienceYears: Number(form.experienceYears), fee: Number(form.fee) }), "Doctor created");
    setForm(empty);
  };
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  if (!report || !pending) return <Spinner />;
  const total = report.reduce((n, r) => n + r.appointments, 0);
  const max = Math.max(1, ...report.map((r) => r.appointments));

  return (
    <>
      <div className="page-head"><div><h1>Admin dashboard</h1><p className="muted">Approve doctors and watch activity. <Live /></p></div>
        <button className="btn" onClick={() => setShowForm(!showForm)}>{showForm ? "Close form" : "+ Add doctor"}</button></div>
      <div className="grid stats">
        <Stat icon="clock" value={pending.length} label="Awaiting approval" />
        <Stat icon="users" value={report.length} label="Active doctors" />
        <Stat icon="activity" value={total} label="Appointments" />
      </div>

      {showForm && (
        <form className="card stack" onSubmit={submit}>
          <h2>Add doctor (approved immediately)</h2>
          <div className="form-grid">
            <label className="field">Name<input required value={form.name} onChange={set("name")} /></label>
            <label className="field">Email<input type="email" required value={form.email} onChange={set("email")} /></label>
            <label className="field">Password<PasswordInput required minLength={8} value={form.password} onChange={set("password")} /></label>
            <label className="field">Specialization<input required value={form.specialization} onChange={set("specialization")} /></label>
            <label className="field">Experience (years)<input type="number" min="0" value={form.experienceYears} onChange={set("experienceYears")} /></label>
            <label className="field">Fee (₹)<input type="number" min="0" value={form.fee} onChange={set("fee")} /></label>
          </div>
          <div><button className="btn">Create doctor</button></div>
        </form>
      )}

      <div className="card">
        <h2>Doctors waiting for approval</h2>
        {pending.length === 0 ? <Empty icon="check" title="All caught up" text="No doctors are waiting." /> : pending.map((d) => (
          <div className="item" key={d.id}>
            <Avatar name={d.name} />
            <div className="grow"><strong>Dr. {d.name}</strong><p className="muted">{d.specialization} · {d.experienceYears} yrs · ₹{d.fee}</p></div>
            <button className="btn btn-success btn-sm" onClick={() => act(() => api.put(`/admin/doctors/${d.id}/approve`), "Doctor approved")}>Approve</button>
            <button className="btn btn-danger btn-sm" onClick={() => setToReject(d)}>Reject</button>
          </div>
        ))}
      </div>

      <div className="card">
        <h2>Appointments per doctor</h2>
        {report.length === 0 ? <Empty icon="activity" title="No data yet" text="Bookings will show up here." /> : report.map((r) => (
          <div className="item" key={r.doctorName}>
            <span style={{ minWidth: 140 }}>Dr. {r.doctorName}</span>
            <div className="bar-track"><div className="bar" style={{ width: `${(r.appointments / max) * 100}%` }} /></div>
            <strong>{r.appointments}</strong>
          </div>
        ))}
      </div>

      {toReject && <Confirm danger title="Reject doctor?" confirmLabel="Reject" text={`Dr. ${toReject.name}'s registration will be deleted.`}
        onConfirm={() => act(() => api.delete(`/admin/doctors/${toReject.id}/reject`), "Doctor rejected")} onClose={() => setToReject(null)} />}
    </>
  );
}

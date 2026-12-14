import { useEffect, useState } from "react";
import api, { errMsg } from "../api/axios.js";
import { useToast } from "../context/ToastContext.jsx";
import usePolling from "../hooks/usePolling.js";
import Modal, { Confirm } from "../components/Modal.jsx";
import { Avatar, Empty, Live, Spinner, Stat, StatusBadge, addDays, fmtDate, fmtTime } from "../components/ui.jsx";

export default function DoctorSchedule() {
  const [slots, setSlots] = useState(null);
  const [appts, setAppts] = useState(null);
  const [tab, setTab] = useState("appointments");
  const [form, setForm] = useState({ date: addDays(0), start: "", end: "" });
  const [patient, setPatient] = useState(null);
  const [toDelete, setToDelete] = useState(null);
  const toast = useToast();

  const load = async (silent) => {
    try {
      setSlots((await api.get("/slots/me")).data);
      setAppts((await api.get("/appointments/me")).data);
    } catch (e) { if (!silent) { toast.error(errMsg(e)); setSlots((s) => s ?? []); setAppts((a) => a ?? []); } }
  };
  useEffect(() => { load(); }, []);
  usePolling(load);

  const run = async (fn, ok) => {
    try { await fn(); if (ok) toast.success(ok); } catch (e) { toast.error(errMsg(e)); }
    load();
  };
  const addSlot = (e) => { e.preventDefault(); run(() => api.post("/slots", form), "Slot added"); };
  const viewPatient = async (id) => {
    try { setPatient((await api.get(`/patients/by-appointment/${id}`)).data); } catch (e) { toast.error(errMsg(e)); }
  };

  if (!slots || !appts) return <Spinner />;
  const count = (s) => appts.filter((a) => a.status === s).length;
  const byDate = slots.reduce((m, s) => ((m[s.date] = m[s.date] || []).push(s), m), {});

  return (
    <>
      <div className="page-head"><div><h1>My schedule</h1><p className="muted">Manage your availability and patients. <Live /></p></div></div>
      <div className="grid stats">
        <Stat icon="calendar" value={count("BOOKED")} label="Upcoming" />
        <Stat icon="check" value={count("COMPLETED")} label="Completed" />
        <Stat icon="clock" value={slots.filter((s) => !s.booked).length} label="Free slots" />
      </div>
      <div className="tabs">
        <button className={`chip ${tab === "appointments" ? "on" : ""}`} onClick={() => setTab("appointments")}>Appointments</button>
        <button className={`chip ${tab === "slots" ? "on" : ""}`} onClick={() => setTab("slots")}>Manage slots</button>
      </div>

      {tab === "appointments" && (
        <div className="card">
          {appts.length === 0 ? <Empty icon="file" title="No appointments yet" text="They appear here when patients book your slots." /> : appts.map((a) => (
            <div className="item" key={a.id}>
              <Avatar name={a.patientName} />
              <div className="grow"><strong>{a.patientName}</strong><p className="muted">{fmtDate(a.date)} · {fmtTime(a.start)}</p></div>
              <StatusBadge status={a.status} />
              {a.status !== "CANCELLED" && <button className="btn btn-ghost btn-sm" onClick={() => viewPatient(a.id)}>View patient</button>}
              {a.status === "BOOKED" && <button className="btn btn-success btn-sm" onClick={() => run(() => api.put(`/appointments/${a.id}/complete`), "Marked as completed")}>Complete</button>}
            </div>
          ))}
        </div>
      )}

      {tab === "slots" && (
        <>
          <form className="card stack" onSubmit={addSlot}>
            <h2>Add a slot</h2>
            <div className="form-grid">
              <label className="field">Date<input type="date" min={addDays(0)} required value={form.date} onChange={(e) => setForm({ ...form, date: e.target.value })} /></label>
              <label className="field">Start<input type="time" required value={form.start} onChange={(e) => setForm({ ...form, start: e.target.value })} /></label>
              <label className="field">End<input type="time" required value={form.end} onChange={(e) => setForm({ ...form, end: e.target.value })} /></label>
            </div>
            <div><button className="btn">Add slot</button></div>
          </form>
          <div className="card">
            <h2>Your slots</h2>
            {slots.length === 0 ? <Empty icon="clock" title="No slots yet" text="Add your first available time above." /> : Object.entries(byDate).map(([date, list]) => (
              <div key={date}><h3 style={{ marginTop: 12 }}>{fmtDate(date)}</h3>
                <div className="chips">
                  {list.map((s) => s.booked
                    ? <span key={s.id} className="chip booked">{fmtTime(s.start)} · booked</span>
                    : <button key={s.id} className="chip" title="Delete slot" onClick={() => setToDelete(s)}>{fmtTime(s.start)} ✕</button>)}
                </div>
              </div>
            ))}
          </div>
        </>
      )}

      {patient && (
        <Modal title={patient.name} onClose={() => setPatient(null)} actions={<button className="btn" onClick={() => setPatient(null)}>Close</button>}>
          <div className="kv">
            <div><small>Age</small>{patient.age ?? "—"}</div><div><small>Gender</small>{patient.gender || "—"}</div>
            <div><small>Blood group</small>{patient.bloodGroup || "—"}</div><div><small>Phone</small>{patient.phone || "—"}</div>
          </div>
          <h3>Allergies</h3><div className="note">{patient.allergies || "None recorded"}</div>
          <h3>Medical history</h3><div className="note">{patient.medicalHistory || "None recorded"}</div>
        </Modal>
      )}
      {toDelete && <Confirm danger title="Delete this slot?" confirmLabel="Delete" text={`${fmtDate(toDelete.date)} at ${fmtTime(toDelete.start)} will be removed.`}
        onConfirm={() => run(() => api.delete(`/slots/${toDelete.id}`), "Slot deleted")} onClose={() => setToDelete(null)} />}
    </>
  );
}

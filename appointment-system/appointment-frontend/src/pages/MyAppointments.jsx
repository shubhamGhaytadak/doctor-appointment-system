import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import api, { errMsg } from "../api/axios.js";
import { useToast } from "../context/ToastContext.jsx";
import usePolling from "../hooks/usePolling.js";
import Modal, { Confirm } from "../components/Modal.jsx";
import SlotPicker from "../components/SlotPicker.jsx";
import { Avatar, Empty, Live, Spinner, StatusBadge, fmtDate, fmtTime } from "../components/ui.jsx";

const FILTERS = ["ALL", "BOOKED", "COMPLETED", "CANCELLED"];

function RescheduleModal({ appt, onClose, onDone }) {
  const toast = useToast();
  const [slotId, setSlotId] = useState(null);
  const [busy, setBusy] = useState(false);
  const [key, setKey] = useState(0);

  const save = async () => {
    setBusy(true);
    try { await api.put(`/appointments/${appt.id}/reschedule`, { slotId }); toast.success("Appointment rescheduled"); onDone(); }
    catch (e) { toast.error(errMsg(e)); setKey((k) => k + 1); }
    finally { setBusy(false); }
  };

  return (
    <Modal title="Reschedule appointment" onClose={onClose} actions={<>
      <button className="btn btn-ghost" onClick={onClose}>Close</button>
      <button className="btn" disabled={!slotId || busy} onClick={save}>{busy ? "Saving…" : "Confirm new time"}</button>
    </>}>
      <p className="muted">Dr. {appt.doctorName} · currently {fmtDate(appt.date)} at {fmtTime(appt.start)}</p>
      <SlotPicker doctorId={appt.doctorId} selected={slotId} onSelect={setSlotId} refreshKey={key} />
    </Modal>
  );
}

export default function MyAppointments() {
  const [list, setList] = useState(null);
  const [filter, setFilter] = useState("ALL");
  const [toCancel, setToCancel] = useState(null);
  const [toMove, setToMove] = useState(null);
  const toast = useToast();

  const load = (silent) => api.get("/appointments/me").then((r) => setList(r.data))
    .catch((e) => { if (!silent) { toast.error(errMsg(e)); setList((l) => l ?? []); } });
  useEffect(() => { load(); }, []);
  usePolling(load);

  const cancel = async (id) => {
    try { await api.put(`/appointments/${id}/cancel`); toast.success("Appointment cancelled"); }
    catch (e) { toast.error(errMsg(e)); }
    load();
  };

  const shown = (list || []).filter((a) => filter === "ALL" || a.status === filter);

  return (
    <>
      <div className="page-head"><div><h1>My appointments</h1><p className="muted">Your upcoming and past visits. <Live /></p></div>
        <Link className="btn" to="/doctors">+ Book new</Link></div>
      <div className="tabs">
        {FILTERS.map((f) => <button key={f} className={`chip ${filter === f ? "on" : ""}`} onClick={() => setFilter(f)}>{f[0] + f.slice(1).toLowerCase()}</button>)}
      </div>
      <div className="card">
        {list === null ? <Spinner /> : shown.length === 0 ? <Empty icon="calendar" title="No appointments here" text="Book a doctor to get started." /> : shown.map((a) => {
          const d = new Date(a.date + "T00:00:00");
          return (
            <div className="item" key={a.id}>
              <div className="datebox"><b>{d.getDate()}</b><span>{d.toLocaleString(undefined, { month: "short" })}</span></div>
              <Avatar name={a.doctorName} />
              <div className="grow"><strong>Dr. {a.doctorName}</strong><p className="muted">{d.toLocaleDateString(undefined, { weekday: "long" })} · {fmtTime(a.start)}</p></div>
              <StatusBadge status={a.status} />
              {a.status === "BOOKED" && <button className="btn btn-ghost btn-sm" onClick={() => setToMove(a)}>Reschedule</button>}
              {a.status === "BOOKED" && <button className="btn btn-danger btn-sm" onClick={() => setToCancel(a)}>Cancel</button>}
            </div>
          );
        })}
      </div>
      {toMove && <RescheduleModal appt={toMove} onClose={() => setToMove(null)} onDone={() => { setToMove(null); load(); }} />}
      {toCancel && <Confirm danger title="Cancel appointment?" confirmLabel="Yes, cancel"
        text={`Your visit with Dr. ${toCancel.doctorName} on ${toCancel.date} will be cancelled and the slot freed.`}
        onConfirm={() => cancel(toCancel.id)} onClose={() => setToCancel(null)} />}
    </>
  );
}

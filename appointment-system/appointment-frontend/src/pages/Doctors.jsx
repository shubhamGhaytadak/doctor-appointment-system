import { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import api, { errMsg } from "../api/axios.js";
import { useToast } from "../context/ToastContext.jsx";
import Modal from "../components/Modal.jsx";
import SlotPicker from "../components/SlotPicker.jsx";
import { Avatar, Empty, Spinner } from "../components/ui.jsx";

function BookingModal({ doctor, onClose, onBooked }) {
  const toast = useToast();
  const [slotId, setSlotId] = useState(null);
  const [busy, setBusy] = useState(false);
  const [key, setKey] = useState(0);

  const book = async () => {
    setBusy(true);
    try { await api.post("/appointments", { slotId }); toast.success("Appointment booked!"); onBooked(); }
    catch (e) { toast.error(errMsg(e)); setKey((k) => k + 1); }
    finally { setBusy(false); }
  };

  return (
    <Modal title={`Book with Dr. ${doctor.name}`} onClose={onClose} actions={<>
      <button className="btn btn-ghost" onClick={onClose}>Close</button>
      <button className="btn" disabled={!slotId || busy} onClick={book}>{busy ? "Booking…" : "Confirm booking"}</button>
    </>}>
      <p className="muted" style={{ marginBottom: 8 }}>{doctor.specialization} · Fee ₹{doctor.fee}</p>
      <SlotPicker doctorId={doctor.id} selected={slotId} onSelect={setSlotId} refreshKey={key} />
    </Modal>
  );
}

export default function Doctors() {
  const [doctors, setDoctors] = useState(null);
  const [query, setQuery] = useState("");
  const [picked, setPicked] = useState(null);
  const navigate = useNavigate();
  const toast = useToast();

  useEffect(() => {
    api.get("/doctors").then((r) => setDoctors(r.data)).catch((e) => { toast.error(errMsg(e)); setDoctors([]); });
  }, []);

  const specs = useMemo(() => [...new Set((doctors || []).map((d) => d.specialization))], [doctors]);
  const shown = (doctors || []).filter((d) =>
    `${d.name} ${d.specialization}`.toLowerCase().includes(query.trim().toLowerCase()));

  return (
    <>
      <div className="page-head"><div><h1>Find a doctor</h1><p className="muted">Pick a specialist and book a time that suits you.</p></div></div>
      <div className="card">
        <input placeholder="Search by name or specialization…" value={query} onChange={(e) => setQuery(e.target.value)} />
        <div className="chips">
          <button className={`chip ${query === "" ? "on" : ""}`} onClick={() => setQuery("")}>All</button>
          {specs.map((s) => <button key={s} className={`chip ${query === s ? "on" : ""}`} onClick={() => setQuery(s)}>{s}</button>)}
        </div>
      </div>

      {doctors === null ? <Spinner /> : shown.length === 0 ? <div className="card"><Empty icon="search" title="No doctors found" text="Try a different search." /></div> : (
        <div className="grid">
          {shown.map((d) => (
            <div className="card hoverable" key={d.id} style={{ marginBottom: 0 }}>
              <div className="row"><Avatar name={d.name} size={52} /><div><h3>Dr. {d.name}</h3><span className="badge badge-spec">{d.specialization}</span></div></div>
              <div className="kv"><div><small>Experience</small>{d.experienceYears} yrs</div><div><small>Fee</small>₹{d.fee}</div></div>
              <button className="btn btn-block" onClick={() => setPicked(d)}>Book appointment</button>
            </div>
          ))}
        </div>
      )}
      {picked && <BookingModal doctor={picked} onClose={() => setPicked(null)} onBooked={() => navigate("/my-appointments")} />}
    </>
  );
}

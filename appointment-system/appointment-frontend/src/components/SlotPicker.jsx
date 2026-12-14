import { useEffect, useState } from "react";
import api, { errMsg } from "../api/axios.js";
import { useToast } from "../context/ToastContext.jsx";
import { Empty, Spinner, addDays, fmtTime } from "./ui.jsx";

/** 7-day strip + date input + free time chips for one doctor. */
export default function SlotPicker({ doctorId, selected, onSelect, refreshKey = 0, excludeId }) {
  const toast = useToast();
  const [date, setDate] = useState(addDays(0));
  const [slots, setSlots] = useState(null);
  const days = Array.from({ length: 7 }, (_, i) => addDays(i));

  useEffect(() => {
    let live = true;
    setSlots(null); onSelect(null);
    api.get(`/doctors/${doctorId}/slots`, { params: { date } })
      .then((r) => live && setSlots(r.data.filter((s) => s.id !== excludeId)))
      .catch((e) => { toast.error(errMsg(e)); live && setSlots([]); });
    return () => { live = false; };
  }, [date, doctorId, refreshKey]);

  return (
    <>
      <div className="daystrip">
        {days.map((d) => {
          const dt = new Date(d + "T00:00:00");
          return (
            <button key={d} className={`day ${d === date ? "on" : ""}`} onClick={() => setDate(d)}>
              <small>{dt.toLocaleDateString(undefined, { weekday: "short" })}</small><b>{dt.getDate()}</b>
            </button>
          );
        })}
      </div>
      <label className="field">Or choose another date
        <input type="date" min={addDays(0)} value={date} onChange={(e) => e.target.value && setDate(e.target.value)} />
      </label>
      <h3 style={{ marginTop: 14 }}>Available times</h3>
      {slots === null ? <Spinner /> : slots.length === 0 ? <Empty icon="clock" title="No free slots on this date" text="Try another day." /> : (
        <div className="chips">
          {slots.map((s) => <button key={s.id} className={`chip ${selected === s.id ? "on" : ""}`} onClick={() => onSelect(s.id)}>{fmtTime(s.start)}</button>)}
        </div>
      )}
    </>
  );
}

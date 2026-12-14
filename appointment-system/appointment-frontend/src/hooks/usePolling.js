import { useEffect, useRef } from "react";

/** Calls fn(true) every `ms` while the tab is visible (true = silent refresh). */
export default function usePolling(fn, ms = 30000) {
  const ref = useRef(fn);
  ref.current = fn;
  useEffect(() => {
    const id = setInterval(() => { if (!document.hidden) ref.current(true); }, ms);
    return () => clearInterval(id);
  }, [ms]);
}

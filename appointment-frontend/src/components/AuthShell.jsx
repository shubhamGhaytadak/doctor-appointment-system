import { Icon, Logo } from "./ui.jsx";

export default function AuthShell({ title, subtitle, children }) {
  return (
    <div className="auth-split">
      <aside className="auth-aside">
        <div className="row"><Logo size={38} /><strong style={{ fontSize: "1.2rem" }}>MediBook</strong></div>
        <h1>Healthcare scheduling, made simple.</h1>
        <ul>
          <li><Icon name="calendar" /> Book a doctor in under a minute</li>
          <li><Icon name="clock" /> Real-time slot availability</li>
          <li><Icon name="shield" /> Your health details stay private</li>
        </ul>
      </aside>
      <section className="auth-main">
        <div className="auth-box"><h2>{title}</h2><p className="muted" style={{ marginBottom: 16 }}>{subtitle}</p>{children}</div>
      </section>
    </div>
  );
}

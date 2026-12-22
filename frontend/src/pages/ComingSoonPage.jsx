import { Link } from 'react-router-dom';

/** Placeholder for the screens of the next steps. */
export default function ComingSoonPage({ title }) {
  return (
    <main style={{ maxWidth: 640, margin: '96px auto', padding: '0 24px', textAlign: 'center' }}>
      <h1 style={{ fontSize: 28, letterSpacing: '-0.02em', margin: '0 0 8px' }}>{title}</h1>
      <p style={{ color: 'var(--text-muted)', margin: '0 0 24px' }}>This page is not built yet.</p>
      <Link to="/map" style={{ color: 'var(--primary)', fontWeight: 600 }}>Back to the map</Link>
    </main>
  );
}

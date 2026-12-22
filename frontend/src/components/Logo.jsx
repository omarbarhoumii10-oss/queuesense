/** Blue location pin with a ring, as in the design reference. */
export default function Logo({ size = 28, withText = true }) {
  return (
    <span style={{ display: 'inline-flex', alignItems: 'center', gap: 8 }}>
      <svg width={size} height={size} viewBox="0 0 28 28" aria-hidden="true">
        <path
          d="M14 2.5c-5.5 0-10 4.3-10 9.7 0 6.4 7.7 12.6 9.2 13.7a1.3 1.3 0 0 0 1.6 0c1.5-1.1 9.2-7.3 9.2-13.7 0-5.4-4.5-9.7-10-9.7Z"
          fill="#2563EB"
        />
        <circle cx="14" cy="12.2" r="5.2" fill="none" stroke="#fff" strokeWidth="2.4" />
        <circle cx="14" cy="12.2" r="1.8" fill="#fff" />
      </svg>
      {withText && (
        <span style={{ fontWeight: 700, fontSize: 19, letterSpacing: '-0.02em', color: '#111827' }}>
          QueueSense
        </span>
      )}
    </span>
  );
}

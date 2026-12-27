const WAVES = Array.from({ length: 13 }, (_, row) => ({
  y: 402 + row * 19,
  swell: 6 + row * 0.9,
  color: row % 5 === 2 ? 'var(--stitch-gold)' : row % 5 === 4 ? 'var(--stitch-sky)' : 'var(--stitch-white)',
  offset: row % 2 ? 13 : 0,
}));
const SUN_RINGS = [16, 32, 48, 64, 80, 96];
const HILLS = Array.from({ length: 6 }, (_, row) => row * 15);

function wave(y: number, swell: number) {
  return `M-40 ${y} q45 ${-swell * 2} 90 0 ${'t90 0 '.repeat(9)}`;
}

/** A river at sunrise, drawn in rows of running stitch. */
export function StitchedRiver() {
  return (
    <svg className="river" viewBox="0 0 720 640" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
      <g fill="none" strokeLinecap="round" strokeWidth="4.5">
        <g stroke="var(--stitch-gold)" strokeDasharray="13 10">
          {SUN_RINGS.map((r) => (
            <circle key={r} cx="500" cy="200" r={r} />
          ))}
        </g>
        <g stroke="var(--stitch-sky)" strokeDasharray="15 11">
          {HILLS.map((d) => (
            <path key={d} d={`M-20 ${312 + d} Q130 ${190 + d * 1.35} 290 ${330 + d * 0.8} T740 ${318 + d}`} />
          ))}
        </g>
        <rect x="-10" y="388" width="740" height="260" fill="var(--field)" stroke="none" />
        {WAVES.map((w) => (
          <path key={w.y} d={wave(w.y, w.swell)} stroke={w.color} strokeDasharray="16 10" strokeDashoffset={w.offset} />
        ))}
        <path d="M150 452 Q262 520 392 446 Q350 512 262 514 Q186 512 150 452Z" fill="var(--field)" stroke="none" />
        <g stroke="var(--stitch-white)" strokeDasharray="11 7">
          <path d="M150 452 Q262 520 392 446" />
          <path d="M160 468 Q186 514 262 516 Q346 514 382 462" />
          <path d="M184 487 Q262 526 354 483" stroke="var(--stitch-gold)" />
        </g>
        <path d="M268 474 V292 Q352 360 330 452 Q300 474 268 474Z" fill="var(--field)" stroke="none" />
        <g stroke="var(--stitch-gold)" strokeDasharray="11 7">
          <path d="M268 482 V286" stroke="var(--stitch-white)" />
          <path d="M276 300 Q354 366 332 446 Q304 464 276 464" />
          <path d="M278 328 Q330 376 314 438 Q298 448 278 448" />
          <path d="M280 356 Q306 388 298 424 Q290 430 280 430" />
        </g>
        <g stroke="var(--stitch-white)" strokeDasharray="9 6">
          <path d="M96 128 q18 -22 34 0 q16 -22 34 0" />
          <path d="M196 84 q14 -17 26 0 q12 -17 26 0" />
          <path d="M214 164 q12 -15 23 0 q11 -15 23 0" />
        </g>
      </g>
    </svg>
  );
}

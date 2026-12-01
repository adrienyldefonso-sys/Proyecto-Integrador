// Panel ilustrado del acceso: andenes y montañas andinas con el "ojo" que revisa una hoja de papa.
// Todo es SVG y CSS, sin imágenes externas, así carga rápido y funciona sin conexión a otros sitios.
const ESTRELLAS = [
  [62, 70, 1.4], [140, 140, 1], [228, 58, 1.2], [318, 118, 0.9], [96, 236, 1.1], [690, 90, 1.3],
  [742, 186, 0.9], [470, 64, 1], [380, 200, 0.8], [660, 300, 1], [40, 330, 0.9], [210, 300, 1.2],
]

const COLORES_ANDEN = ['#1d4a27', '#21532c', '#255c31', '#2a6636', '#2f703b', '#347a40', '#3a8446', '#408e4c', '#47984f']

// Cada andén es una franja curva; los de abajo se ven más grandes por la perspectiva
const ANDENES = COLORES_ANDEN.map((color, i) => {
  const y = 650 + i * 30 + i * i * 4.5
  const onda = 26 - i * 2
  return {
    color,
    borde: `M0 ${y} C 220 ${y - onda}, 560 ${y + onda}, 800 ${y - onda / 2}`,
    franja: `M0 ${y} C 220 ${y - onda}, 560 ${y + onda}, 800 ${y - onda / 2} L800 1000 L0 1000 Z`,
  }
})

export default function ArteAcceso() {
  return (
    <aside className="ingreso-arte" aria-hidden="true">
      <svg className="arte-svg" viewBox="0 0 800 1000" preserveAspectRatio="xMidYMid slice" focusable="false">
        <defs>
          <linearGradient id="arte-cielo" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0" stopColor="#081710" />
            <stop offset="0.5" stopColor="#123520" />
            <stop offset="1" stopColor="#2b6234" />
          </linearGradient>
          <radialGradient id="arte-sol">
            <stop offset="0" stopColor="#f7d774" stopOpacity="0.9" />
            <stop offset="0.45" stopColor="#e0a83a" stopOpacity="0.28" />
            <stop offset="1" stopColor="#e0a83a" stopOpacity="0" />
          </radialGradient>
          <linearGradient id="arte-barrido-color" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0" stopColor="#f2c744" stopOpacity="0" />
            <stop offset="0.85" stopColor="#f2c744" stopOpacity="0.28" />
            <stop offset="1" stopColor="#f2c744" stopOpacity="0.9" />
          </linearGradient>
          <linearGradient id="arte-cordillera" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0" stopColor="#4a7a66" />
            <stop offset="0.35" stopColor="#2c5a45" />
            <stop offset="1" stopColor="#1a4426" />
          </linearGradient>
          <clipPath id="arte-lente">
            <circle cx="400" cy="430" r="150" />
          </clipPath>
          <filter id="arte-grano">
            <feTurbulence type="fractalNoise" baseFrequency="0.85" numOctaves="2" stitchTiles="stitch" />
            <feColorMatrix type="saturate" values="0" />
          </filter>
        </defs>

        <rect width="800" height="1000" fill="url(#arte-cielo)" />
        {ESTRELLAS.map(([x, y, r]) => (
          <circle key={`${x}-${y}`} cx={x} cy={y} r={r} fill="#e8f2ea" className="arte-estrella" />
        ))}

        <circle cx="610" cy="260" r="230" fill="url(#arte-sol)" />
        <circle cx="610" cy="260" r="52" fill="#f2c744" opacity="0.92" />

        {/* Cordillera lejana con nevados */}
        <path
          d="M0 560 L90 470 L160 520 L260 400 L340 470 L420 372 L520 470 L600 410 L700 482 L800 430 L800 1000 L0 1000 Z"
          fill="url(#arte-cordillera)"
        />
        <path
          d="M0 560 L90 470 L160 520 L260 400 L340 470 L420 372 L520 470 L600 410 L700 482 L800 430"
          fill="none"
          stroke="#cfe6d4"
          strokeOpacity="0.3"
          strokeWidth="1.5"
          strokeLinejoin="round"
        />
        <path d="M260 400 L236 429 L250 423 L261 436 L272 421 L287 424 Z" fill="#e6efe8" opacity="0.85" />
        <path d="M420 372 L392 406 L408 399 L421 413 L434 398 L451 404 Z" fill="#e6efe8" opacity="0.9" />
        <path d="M600 410 L582 431 L594 428 L603 438 L613 427 L626 429 Z" fill="#e6efe8" opacity="0.8" />

        <path
          d="M0 640 C 120 560, 220 600, 320 566 S 520 520, 620 580 S 760 556, 800 570 L800 1000 L0 1000 Z"
          fill="#1a4524"
        />

        {/* Andenes */}
        {ANDENES.map((anden) => (
          <g key={anden.franja}>
            <path d={anden.franja} fill={anden.color} />
            <path d={anden.borde} fill="none" stroke="#a9d6b0" strokeOpacity="0.22" strokeWidth="1.5" />
          </g>
        ))}

        {/* El ojo: lente que revisa una hoja */}
        <circle cx="400" cy="430" r="150" fill="#0b1d12" fillOpacity="0.45" />
        <g clipPath="url(#arte-lente)">
          <path
            d="M400 330 C 478 370, 486 478, 400 540 C 314 478, 322 370, 400 330 Z"
            fill="#4f9a5a"
            stroke="#a9d6b0"
            strokeWidth="2"
          />
          <path d="M400 340 L400 532 M400 400 L440 380 M400 440 L446 424 M400 400 L360 380 M400 470 L356 452" stroke="#2b6234" strokeWidth="3" strokeLinecap="round" />
          <circle cx="432" cy="452" r="14" fill="#6b3b22" />
          <circle cx="432" cy="452" r="22" fill="none" stroke="#c99700" strokeOpacity="0.55" strokeWidth="3" />
          <circle cx="372" cy="418" r="7" fill="#6b3b22" opacity="0.85" />
          <rect className="arte-barrido" x="250" y="250" width="300" height="60" fill="url(#arte-barrido-color)" />
        </g>
        <circle cx="400" cy="430" r="150" fill="none" stroke="#e6efe8" strokeOpacity="0.6" strokeWidth="1.5" />
        <g className="arte-anillo">
          <circle cx="400" cy="430" r="176" fill="none" stroke="#e6efe8" strokeOpacity="0.45" strokeWidth="1.5" strokeDasharray="2 9" />
          <path d="M400 248 L400 266 M400 594 L400 612 M218 430 L236 430 M564 430 L582 430" stroke="#f2c744" strokeWidth="2.5" strokeLinecap="round" />
        </g>
        {/* Recuadro de detección: la IA encuentra la mancha */}
        <g className="arte-objetivo" stroke="#f2c744" strokeWidth="2.5" fill="none" strokeLinecap="round">
          <path d="M404 432 V424 H412 M452 424 H460 V432 M460 472 V480 H452 M412 480 H404 V472" />
        </g>

        <rect width="800" height="1000" filter="url(#arte-grano)" opacity="0.08" />
      </svg>

      <div className="arte-velo" />

      <div className="arte-superior">
        <span>Sanidad vegetal</span>
        <span>Cultivos de papa · Perú</span>
      </div>

      <div className="arte-tarjeta">
        <span className="arte-punto" />
        <div>
          <strong>Del campo al panel</strong>
          <span>Fotos de la app, revisadas por especialistas</span>
        </div>
      </div>

      <div className="arte-inferior">
        <h2>
          Un ojo en cada <em>chakra</em>.
        </h2>
        <p>Detección con inteligencia artificial, revisión de especialistas y avisos por zona para proteger los cultivos de papa.</p>
        <ul className="arte-chips">
          <li>Detección con IA</li>
          <li>Revisión experta</li>
          <li>Alertas por zona</li>
        </ul>
      </div>
    </aside>
  )
}

// Paisaje de cabecera: colinas y surcos dibujados en SVG, sin imágenes externas
export default function Paisaje() {
  return (
    <svg className="resumen-paisaje" viewBox="0 0 1200 220" preserveAspectRatio="xMidYMax slice" aria-hidden="true" focusable="false">
      <circle cx="1010" cy="62" r="30" className="paisaje-sol" />
      <path d="M0 128 C 160 84, 330 104, 500 132 S 860 92, 1200 124 L1200 220 L0 220 Z" className="paisaje-colina-lejana" />
      <path d="M0 168 C 220 124, 420 152, 620 170 S 980 134, 1200 160 L1200 220 L0 220 Z" className="paisaje-colina" />
      {[0, 1, 2, 3].map((i) => (
        <path key={i} d={`M0 ${190 + i * 8} Q 600 ${182 + i * 8} 1200 ${188 + i * 8}`} className="paisaje-surco" />
      ))}
    </svg>
  )
}

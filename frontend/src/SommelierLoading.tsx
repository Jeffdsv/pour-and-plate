import { useEffect, useState } from 'react'
import './sommelier.css'

const DEFAULT_LINES = [
  'The sommelier is walking down to the cellar...',
  'Reading the wine reviews...',
  'Comparing prices...',
]

// a small pixel sommelier who walks to the wine rack, browses it and brings back a bottle while the ai works
// lines change every three seconds, so a long wait feels like something is happening
export default function SommelierLoading({ lines = DEFAULT_LINES }: { lines?: string[] }) {
  const [index, setIndex] = useState(0)

  useEffect(() => {
    const timer = setInterval(() => setIndex((current) => (current + 1) % lines.length), 3000)
    return () => clearInterval(timer)
  }, [lines.length])

  return (
    <div className="sommelier" role="status" aria-live="polite">
      <svg className="sommelier-scene" viewBox="0 0 240 80" shapeRendering="crispEdges" aria-hidden="true">
        {/* the cellar floor */}
        <rect x="0" y="72" width="240" height="2" fill="#e7c46c" opacity="0.35" />

        {/* the wine rack with its bottles, one of them is taken */}
        <g>
          <rect x="182" y="18" width="4" height="54" fill="#5a2a1a" />
          <rect x="230" y="18" width="4" height="54" fill="#5a2a1a" />
          <rect x="182" y="34" width="52" height="3" fill="#5a2a1a" />
          <rect x="182" y="52" width="52" height="3" fill="#5a2a1a" />
          <rect x="182" y="69" width="52" height="3" fill="#5a2a1a" />
          <rect className="sommelier-taken" x="190" y="22" width="6" height="12" fill="#6b0f2a" />
          <rect x="204" y="22" width="6" height="12" fill="#e8d98c" />
          <rect x="218" y="22" width="6" height="12" fill="#6b0f2a" />
          <rect x="190" y="40" width="6" height="12" fill="#e9a2a6" />
          <rect x="204" y="40" width="6" height="12" fill="#6b0f2a" />
          <rect x="218" y="40" width="6" height="12" fill="#e8d98c" />
          <rect x="197" y="57" width="6" height="12" fill="#e8d98c" />
          <rect x="211" y="57" width="6" height="12" fill="#6b0f2a" />
        </g>

        {/* the sommelier, he walks right, reaches up, then walks back facing left */}
        <g className="sommelier-walker">
          <rect x="6" y="17" width="10" height="4" fill="#3b2414" />
          <rect x="6" y="20" width="10" height="10" fill="#f2c9a0" />
          <rect x="13" y="24" width="2" height="2" fill="#1d1d1d" />
          <rect x="4" y="30" width="14" height="20" fill="#1d1d1d" />
          <rect x="9" y="30" width="4" height="12" fill="#f4f1ea" />
          <rect x="8" y="31" width="6" height="2" fill="#6b0f2a" />
          <rect x="10" y="38" width="2" height="2" fill="#e7c46c" />
          <rect className="sommelier-leg-a" x="6" y="50" width="4" height="22" fill="#2a2a2a" />
          <rect className="sommelier-leg-b" x="12" y="50" width="4" height="22" fill="#2a2a2a" />
          <g className="sommelier-arm">
            <rect x="16" y="31" width="3" height="13" fill="#1d1d1d" />
            <rect x="16" y="44" width="3" height="3" fill="#f2c9a0" />
            <g className="sommelier-carried">
              <rect x="16" y="41" width="3" height="4" fill="#3a0c18" />
              <rect x="15" y="45" width="5" height="11" fill="#6b0f2a" />
            </g>
          </g>
        </g>
      </svg>
      <p key={index} className="sommelier-line">
        {lines[index]}
      </p>
    </div>
  )
}
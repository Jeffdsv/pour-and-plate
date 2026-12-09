import { useEffect, useRef, useState, type CSSProperties } from 'react'
import { Link } from 'react-router'
import { fetchGems, formatPrice, type Currency, type GemRegion, type WineColour } from './wine'
import './wine.css'

// the bottles in the rack, tint is the colour of the glass
const BOTTLES: { colour: WineColour; label: string; tint: string }[] = [
  { colour: 'RED', label: 'Red', tint: '#6b0f2a' },
  { colour: 'WHITE', label: 'White', tint: '#e8d98c' },
  { colour: 'ROSE', label: 'Rosé', tint: '#e9a2a6' },
  { colour: 'SPARKLING', label: 'Sparkling', tint: '#f0e2a0' },
  { colour: 'ORANGE', label: 'Orange', tint: '#d9893c' },
]

// one wine label, design A: country and grapes small, the region big, then the story and producers
function GemLabel({ gem, currency }: { gem: GemRegion; currency: Currency }) {
  return (
    <article className="wine-label">
      {gem.source === 'AI' && <span className="wine-ai-tag" title="Found by the AI guide">AI</span>}
      <p className="wine-label-top">
        {gem.country} · {gem.grapes}
      </p>
      <h3 className="wine-label-name">{gem.region}</h3>
      <span className="wine-label-tag">{gem.tag}</span>
      <p className="wine-label-why">{gem.why}</p>
      {gem.style && <p className="wine-label-style">{gem.style}</p>}

      {gem.producers.length > 0 && (
        <ul className="wine-producers">
          {gem.producers.map((producer) => (
            <li key={producer.name}>
              <span className="wine-producer-name">{producer.name}</span>
              <span className={`wine-producer-price${producer.priceMin === null ? ' unknown' : ''}`}>
                {formatPrice(producer, currency)}
              </span>
              {producer.note && <span className="wine-producer-note">{producer.note}</span>}
            </li>
          ))}
        </ul>
      )}
    </article>
  )
}

// the gems page: pick a bottle in the rack and its gems open further down
export default function WineGemsPage() {
  const [colour, setColour] = useState<WineColour | null>(null)
  const [gems, setGems] = useState<GemRegion[]>([])
  const [currency, setCurrency] = useState<Currency>('SEK')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  // the place the page scrolls to when the gems have loaded
  const resultsRef = useRef<HTMLElement>(null)

  // clicking a bottle loads its gems, clicking it again closes them
  async function pickBottle(picked: WineColour) {
    if (picked === colour) {
      setColour(null)
      setGems([])
      return
    }
    setColour(picked)
    setLoading(true)
    setError(null)
    try {
      const answer = await fetchGems({ colour: picked })
      setGems(answer.gems)
      setCurrency(answer.currency)
    } catch {
      setError('Could not load the wines. Try again.')
    } finally {
      setLoading(false)
    }
  }

  // when new gems have arrived, glide down to them
  useEffect(() => {
    if (gems.length > 0) {
      resultsRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' })
    }
  }, [gems])

  const picked = BOTTLES.find((bottle) => bottle.colour === colour)

  return (
    <div className="wine wine-hub wine-gems">
      <Link to="/wine" className="wine-back">← Wine</Link>

      <div className="wine-hub-hero">
        <h1 className="wine-hub-title">
          Pick a <em>bottle</em>
        </h1>
        <p className="wine-hub-lead">Entry wines from top estates and hidden regions, sorted by colour.</p>
      </div>

      <div className="wine-rack" role="group" aria-label="Wine colours">
        {BOTTLES.map((bottle) => (
          <button
            key={bottle.colour}
            type="button"
            className={`wine-bottle${bottle.colour === colour ? ' picked' : ''}`}
            style={{ '--tint': bottle.tint } as CSSProperties}
            aria-pressed={bottle.colour === colour}
            onClick={() => pickBottle(bottle.colour)}
          >
            <span className="wine-bottle-shape" aria-hidden="true" />
            <span className="wine-bottle-label">{bottle.label}</span>
          </button>
        ))}
      </div>

      {colour && (
        <section ref={resultsRef} className="wine-results">
          <h2 className="wine-results-title">
            {picked?.label} gems {!loading && <span className="wine-results-count">{gems.length}</span>}
          </h2>

          {loading && <p className="wine-results-note">Opening the cellar…</p>}
          {error && <p className="wine-results-note">{error}</p>}
          {!loading && !error && gems.length === 0 && (
            <p className="wine-results-note">No gems in this colour yet.</p>
          )}

          <div className="wine-labels">
            {gems.map((gem) => (
              <GemLabel key={gem.id} gem={gem} currency={currency} />
            ))}
          </div>
        </section>
      )}
    </div>
  )
}
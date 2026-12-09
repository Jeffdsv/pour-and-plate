import { useEffect, useRef, useState, type CSSProperties, type FormEvent } from 'react'
import { Link } from 'react-router'
import {
  CURRENCIES,
  fetchGems,
  formatPrice,
  updateCurrency,
  type Currency,
  type GemRegion,
  type WineColour,
} from './wine'
import './wine.css'

// the bottles in the rack, tint is the colour of the glass
const BOTTLES: { colour: WineColour; label: string; tint: string }[] = [
  { colour: 'RED', label: 'Red', tint: '#6b0f2a' },
  { colour: 'WHITE', label: 'White', tint: '#e8d98c' },
  { colour: 'ROSE', label: 'Rosé', tint: '#e9a2a6' },
  { colour: 'SPARKLING', label: 'Sparkling', tint: '#f0e2a0' },
  { colour: 'ORANGE', label: 'Orange', tint: '#d9893c' },
]

// how many picks are shown before you click see all
const PICKS = 3

// best first: a known price that fits, then entry wines from top estates, then my own gems before ai ones
function rank(gem: GemRegion): number {
  let score = 0
  if (gem.producers.some((producer) => producer.priceMin !== null)) score += 4
  if (gem.tag === 'Entry wine, top rated estate') score += 2
  if (gem.source === 'CURATED') score += 1
  return score
}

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

// the gems page: pick a bottle, get three picks, see all if you want
export default function WineGemsPage() {
  const [colour, setColour] = useState<WineColour | null>(null)
  const [gems, setGems] = useState<GemRegion[]>([])
  const [currency, setCurrency] = useState<Currency>('SEK')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  // what is typed in the budget field, empty means any price
  const [budget, setBudget] = useState('')

  // false shows the top picks, true shows every gem
  const [showAll, setShowAll] = useState(false)

  // the place the page scrolls to when the gems have loaded
  const resultsRef = useRef<HTMLElement>(null)

  // the budget as a number, or nothing when the field is empty or not a real price
  function maxPrice(): number | undefined {
    const value = Number(budget)
    return budget !== '' && value > 0 ? value : undefined
  }

  // loads the gems for a colour and budget
  async function load(picked: WineColour, price: number | undefined) {
    setLoading(true)
    setError(null)
    try {
      const answer = await fetchGems({ colour: picked, maxPrice: price })
      setGems(answer.gems)
      setCurrency(answer.currency)
    } catch {
      setError('Could not load the wines. Try again.')
    } finally {
      setLoading(false)
    }
  }

  // clicking a bottle loads its gems, clicking it again closes them
  function pickBottle(picked: WineColour) {
    if (picked === colour) {
      setColour(null)
      setGems([])
      return
    }
    setColour(picked)
    setShowAll(false)
    load(picked, maxPrice())
  }

  // the show wines button uses the budget that is typed in
  function applyBudget(event: FormEvent) {
    event.preventDefault()
    if (colour) {
      load(colour, maxPrice())
    }
  }

  // a new currency is saved, the old budget was in the old currency so it is cleared
  async function changeCurrency(next: Currency) {
    try {
      await updateCurrency(next)
      setBudget('')
      if (colour) {
        await load(colour, undefined)
      } else {
        setCurrency(next)
      }
    } catch {
      setError('Could not change the currency. Try again.')
    }
  }

  // when new gems have arrived, glide down to them
  useEffect(() => {
    if (gems.length > 0) {
      resultsRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' })
    }
  }, [gems])

  const picked = BOTTLES.find((bottle) => bottle.colour === colour)
  const sorted = [...gems].sort((a, b) => rank(b) - rank(a))
  const shown = showAll ? sorted : sorted.slice(0, PICKS)
  const colourName = picked?.label.toLowerCase()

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
          <form className="wine-filters" onSubmit={applyBudget}>
            <label className="wine-field">
              <span>Max price per bottle</span>
              <input
                type="number"
                min="1"
                inputMode="numeric"
                placeholder="Any price"
                value={budget}
                onChange={(event) => setBudget(event.target.value)}
              />
            </label>
            <label className="wine-field">
              <span>Currency</span>
              <select value={currency} onChange={(event) => changeCurrency(event.target.value as Currency)}>
                {CURRENCIES.map((code) => (
                  <option key={code} value={code}>
                    {code}
                  </option>
                ))}
              </select>
            </label>
            <button type="submit" className="wine-apply">
              Show wines
            </button>
          </form>

          <h2 className="wine-results-title">
            {showAll ? `All ${colourName} gems` : `Top ${colourName} picks`}
            {!loading && <span className="wine-results-count">{showAll ? gems.length : shown.length}</span>}
          </h2>

          {loading && <p className="wine-results-note">Opening the cellar…</p>}
          {error && <p className="wine-results-note">{error}</p>}
          {!loading && !error && gems.length === 0 && (
            <p className="wine-results-note">No gems fit this budget yet. Try a higher price.</p>
          )}

          <div className="wine-labels">
            {shown.map((gem) => (
              <GemLabel key={gem.id} gem={gem} currency={currency} />
            ))}
          </div>

          {!loading && gems.length > PICKS && (
            <div className="wine-more-row">
              <button type="button" className="wine-more" onClick={() => setShowAll(!showAll)}>
                {showAll ? `Show top ${PICKS} only` : `See all ${gems.length} ${colourName} gems`}
              </button>
            </div>
          )}
        </section>
      )}
    </div>
  )
}
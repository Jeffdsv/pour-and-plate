import { useEffect, useRef, useState, type CSSProperties, type FormEvent } from 'react'
import { Link } from 'react-router'
import DishArt, { DishArtDefs, KindArt } from './DishArt'
import GemLabel from './GemLabel'
import {
  askPairing,
  fetchDishes,
  fetchPairing,
  MATCH_LABELS,
  type PairingDish,
  type PairingWines,
} from './wine'
import './wine.css'
import './pairing.css'

// the colour of the round buttons for each dish
const DISH_COLOURS: Record<string, string> = {
  Meat: '#6b4a3a',
  Poultry: '#9a5a1e',
  Fish: '#2f5a6e',
  Seafood: '#2f4a6e',
  Vegetarian: '#3f6a2a',
  Asian: '#8a2a2a',
  Pasta: '#a8782a',
  Cheese: '#8a7a2a',
}

// the ring of five kinds above an open dish: its height, its widest size and how high each button sits
const RING_HEIGHT = 170
const RING_WIDTH = 360
const RING_Y = [112, 62, 44, 62, 112]

// where the ring sits next to the open dish, anchor is where the gold lines meet the dish
interface Ring {
  left: number
  width: number
  anchor: number
}

// the food and wine page: pick a dish and a kind, or type your own dish, and get three wines
export default function WinePairingPage() {
  const [dishes, setDishes] = useState<PairingDish[]>([])
  const [openDish, setOpenDish] = useState<number | null>(null)
  const [pickedKind, setPickedKind] = useState<number | null>(null)
  const [result, setResult] = useState<PairingWines | null>(null)
  const [text, setText] = useState('')
  // kind is quick from the database, ask can wait for the ai
  const [loading, setLoading] = useState<'kind' | 'ask' | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [ring, setRing] = useState<Ring | null>(null)
  const pageRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    fetchDishes()
      .then(setDishes)
      .catch(() => setError('Could not load the dishes. Try again.'))
  }, [])

  // a click outside the dishes or the escape key closes the open ring
  useEffect(() => {
    if (openDish === null) {
      return
    }
    const closeOnClick = (event: MouseEvent) => {
      if (!(event.target as Element).closest('.pairing-dish')) {
        setOpenDish(null)
      }
    }
    const closeOnEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setOpenDish(null)
      }
    }
    document.addEventListener('mousedown', closeOnClick)
    document.addEventListener('keydown', closeOnEscape)
    return () => {
      document.removeEventListener('mousedown', closeOnClick)
      document.removeEventListener('keydown', closeOnEscape)
    }
  }, [openDish])

  // a click on a dish opens its ring of kinds, a second click closes it
  function toggleDish(id: number, button: HTMLElement) {
    const page = pageRef.current?.getBoundingClientRect()
    if (openDish === id || !page) {
      setOpenDish(null)
      return
    }
    const dish = button.getBoundingClientRect()
    const width = Math.min(RING_WIDTH, page.width - 16)
    const center = dish.left + dish.width / 2
    // the ring stays inside the page, also for the dishes at the edges
    const left = Math.min(Math.max(center - width / 2, page.left + 8), page.right - width - 8)
    setRing({ left: left - dish.left, width, anchor: center - left })
    setOpenDish(id)
  }

  async function pickKind(kindId: number) {
    setPickedKind(kindId)
    setOpenDish(null)
    setLoading('kind')
    setError(null)
    try {
      setResult(await fetchPairing(kindId))
    } catch {
      setError('Could not load the wines. Try again.')
    } finally {
      setLoading(null)
    }
  }

  async function ask(event: FormEvent) {
    event.preventDefault()
    const dish = text.trim()
    if (dish === '' || loading !== null) {
      return
    }
    setPickedKind(null)
    setLoading('ask')
    setError(null)
    try {
      setResult(await askPairing(dish))
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : 'Something went wrong. Try again.')
    } finally {
      setLoading(null)
    }
  }

  return (
    <div className="wine wine-pairing" ref={pageRef}>
      <DishArtDefs />

      <Link to="/wine" className="wine-back">
        ← Wine
      </Link>

      <div className="pairing-hero">
        <h1>
          What are you <em>eating?</em>
        </h1>
        <p>Pick a dish and we will find the bottle.</p>
      </div>

      <div className="pairing-dishes">
        {dishes.map((dish) => (
          <div key={dish.id} className={`pairing-dish${openDish === dish.id ? ' open' : ''}`}>
            {/* the five kinds pop up in a ring above the open dish, joined to it by gold lines */}
            {openDish === dish.id && ring && (
              <div className="pairing-kinds" style={{ left: ring.left, width: ring.width, height: RING_HEIGHT }}>
                <svg className="pairing-kinds-lines" width={ring.width} height={RING_HEIGHT} aria-hidden="true">
                  {dish.kinds.map((kind, index) => (
                    <line
                      key={kind.id}
                      x1={ring.width * (0.1 + index * 0.2)}
                      y1={RING_Y[index] ?? 112}
                      x2={ring.anchor}
                      y2={RING_HEIGHT}
                    />
                  ))}
                </svg>
                {dish.kinds.map((kind, index) => (
                  <button
                    key={kind.id}
                    className={`pairing-kind${pickedKind === kind.id ? ' picked' : ''}`}
                    style={
                      {
                        left: ring.width * (0.1 + index * 0.2),
                        top: RING_Y[index] ?? 112,
                        animationDelay: `${index * 40}ms`,
                        '--base': DISH_COLOURS[dish.name] ?? '#6b2a3a',
                      } as CSSProperties
                    }
                    onClick={() => pickKind(kind.id)}
                    title={kind.hint ?? undefined}
                  >
                    <span className="pairing-kind-circle">
                      <KindArt name={kind.name} />
                    </span>
                    <span className="pairing-kind-name">{kind.name}</span>
                  </button>
                ))}
              </div>
            )}
            <button className="pairing-dish-button" onClick={(event) => toggleDish(dish.id, event.currentTarget)}>
              <DishArt name={dish.name} />
              <span className="pairing-dish-name">{dish.name}</span>
            </button>
          </div>
        ))}
      </div>

      {error && <p className="pairing-error">{error}</p>}

      {result && loading === null && (
        <section className="pairing-result">
          <h2 className="pairing-result-title">{result.dish ? `${result.dish} · ${result.kind}` : result.kind}</h2>
          {result.wines.length === 0 ? (
            <p className="pairing-empty">That does not look like a dish. Try something like lamb tagine.</p>
          ) : (
            <div className="pairing-wines">
              {result.wines.map((wine) => (
                <article key={wine.rank} className="pairing-wine">
                  {wine.source === 'AI' && (
                    <span className="wine-ai-tag" title="Found by the AI sommelier">
                      AI
                    </span>
                  )}
                  <span className="pairing-match">{MATCH_LABELS[wine.rank]}</span>
                  <h3 className="pairing-style">{wine.style}</h3>
                  <p className="pairing-why">{wine.why}</p>
                  {wine.region && <GemLabel gem={wine.region} currency={result.currency} />}
                </article>
              ))}
            </div>
          )}
        </section>
      )}

      <form className="pairing-ask" onSubmit={ask}>
        <h2>Have a specific dish in mind?</h2>
        <div className="pairing-ask-row">
          <input
            value={text}
            onChange={(event) => setText(event.target.value)}
            maxLength={60}
            placeholder="Lamb tagine, sushi, Swedish meatballs..."
            aria-label="Your dish"
          />
          <button type="submit" disabled={loading !== null || text.trim() === ''}>
            Find wine
          </button>
        </div>
        {loading === 'ask' && <p className="pairing-wait">The sommelier is thinking. A new dish can take about 15 seconds.</p>}
      </form>
    </div>
  )
}
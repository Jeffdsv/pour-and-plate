import { useEffect, useRef, useState, type CSSProperties, type FormEvent } from 'react'
import { Link } from 'react-router'
import DishArt, { DishArtDefs, KindArt } from './DishArt'
import BottleLabel from './BottleLabel'
import WineGuide from './WineGuide'
import { explainWineWords } from './wineWords'
import {
  askPairing,
  fetchBottles,
  fetchDishes,
  fetchPairing,
    MATCH_LABELS,
  type BottleMarket,
  type BottleMode,
  type PairingBottles,
  type PairingDish,
  type PairingWine,
  type PairingWines,
  type WineColour,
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

// the colour of the glass for each kind of wine, the same as the rack on the gems page
const TINTS: Record<WineColour, string> = {
  RED: '#6b0f2a',
  WHITE: '#e8d98c',
  ROSE: '#e9a2a6',
  SPARKLING: '#f0e2a0',
  ORANGE: '#d9893c',
}

// the two switches above the bottles, remembered in this browser
const MODE_KEY = 'pairing-bottle-mode'
const MARKET_KEY = 'pairing-bottle-market'

// reads a remembered switch, storage can be turned off so a failure just gives the default
function remembered<T extends string>(key: string, allowed: T[], fallback: T): T {
  try {
    const value = localStorage.getItem(key)
    return allowed.includes(value as T) ? (value as T) : fallback
  } catch {
    return fallback
  }
}

function remember(key: string, value: string) {
  try {
    localStorage.setItem(key, value)
  } catch {
    // nothing to do, the switch still works until the page reloads
  }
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
  // the bottle that was clicked, by its rank
  const [pickedWine, setPickedWine] = useState<number | null>(null)
  const [mode, setMode] = useState<BottleMode>(() => remembered(MODE_KEY, ['GEMS', 'CLASSICS'], 'GEMS'))
  const [market, setMarket] = useState<BottleMarket>(() => remembered(MARKET_KEY, ['SE', 'ANY'], 'SE'))
  // the bottles found so far, by wine, mode and market, so a second click costs nothing
  const [found, setFound] = useState<Record<string, PairingBottles>>({})
  const [finding, setFinding] = useState<string | null>(null)
  const [findError, setFindError] = useState<string | null>(null)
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

  // new wines on the page, so no bottle is picked and nothing is found yet
  function showWines(wines: PairingWines) {
    setResult(wines)
    setPickedWine(null)
    setFound({})
    setFinding(null)
    setFindError(null)
  }

  async function pickKind(kindId: number) {
    setPickedKind(kindId)
    setOpenDish(null)
    setLoading('kind')
    setError(null)
    try {
      showWines(await fetchPairing(kindId))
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
      showWines(await askPairing(dish))
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : 'Something went wrong. Try again.')
    } finally {
      setLoading(null)
    }
  }

  // the bottles for one wine with the switches as they are, from memory, the database or the ai
  async function loadBottles(rank: number, nextMode: BottleMode, nextMarket: BottleMarket) {
    if (!result || result.kindId === null) {
      return
    }
    const key = `${rank}-${nextMode}-${nextMarket}`
    setFindError(null)
    if (found[key]) {
      return
    }
    setFinding(key)
    try {
      const bottles = await fetchBottles(result.kindId, rank, nextMode, nextMarket)
      setFound((previous) => ({ ...previous, [key]: bottles }))
    } catch (failure) {
      setFindError(failure instanceof Error ? failure.message : 'Something went wrong. Try again.')
    } finally {
      setFinding(null)
    }
  }

  function pickWine(wine: PairingWine) {
    setPickedWine(wine.rank)
    loadBottles(wine.rank, mode, market)
  }

  // a switch is remembered and, when a bottle is open, its bottles are fetched again for the new choice
  function changeMode(next: BottleMode) {
    setMode(next)
    remember(MODE_KEY, next)
    if (pickedWine !== null) {
      loadBottles(pickedWine, next, market)
    }
  }

  function changeMarket(next: BottleMarket) {
    setMarket(next)
    remember(MARKET_KEY, next)
    if (pickedWine !== null) {
      loadBottles(pickedWine, mode, next)
    }
  }

  const picked = result?.wines.find((wine) => wine.rank === pickedWine) ?? null
  const pickedKey = picked ? `${picked.rank}-${mode}-${market}` : null
  const pickedBottles = pickedKey ? found[pickedKey] : undefined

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

      {/* your own dish, the ai finds three bottles for it */}
      <form className="pairing-own" onSubmit={ask}>
        <input
          value={text}
          onChange={(event) => setText(event.target.value)}
          maxLength={60}
          placeholder="Or type your own dish, like lamb tagine"
          aria-label="Your own dish"
        />
        <button type="submit" disabled={loading !== null || text.trim() === ''}>
          Find wine
        </button>
      </form>
      {loading === 'ask' && <p className="pairing-wait">The sommelier is thinking. A new dish can take about 15 seconds.</p>}
      {error && <p className="pairing-error">{error}</p>}

      {result && loading === null && (
        <section className="pairing-result">
          <h2 className="pairing-result-title">{result.dish ? `${result.dish} · ${result.kind}` : result.kind}</h2>

          {result.wines.length === 0 ? (
            <p className="pairing-empty">That does not look like a dish. Try something like lamb tagine.</p>
          ) : (
            <>
              {/* the three suggested wines as bottles, best match first */}
              <div className="wine-rack pairing-rack" role="group" aria-label="Suggested wines">
                {result.wines.map((wine) => (
                  <button
                    key={wine.rank}
                    className={`wine-bottle${pickedWine === wine.rank ? ' picked' : ''}`}
                    style={{ '--tint': TINTS[wine.colour] } as CSSProperties}
                    onClick={() => pickWine(wine)}
                  >
                    <span className="pairing-match">{MATCH_LABELS[wine.rank]}</span>
                    <span className="wine-bottle-shape" aria-hidden="true">
                      <span className="pairing-etiquette" />
                    </span>
                    <span className="pairing-bottle-shadow" aria-hidden="true" />
                    <span className="wine-bottle-label pairing-bottle-label">
                      {wine.style}
                      {wine.source === 'AI' && <span className="pairing-ai">AI</span>}
                    </span>
                  </button>
                ))}
              </div>
              {/* short tips for the wine words in the styles, like off dry or oaked */}
              <div className="pairing-tips">
                {explainWineWords(result.wines.map((wine) => wine.style)).map((tip) => (
                  <p key={tip}>
                    <em>{tip}</em>
                  </p>
                ))}
              </div>
              {pickedWine === null && <p className="pairing-hint">Click a bottle to see good ones to buy.</p>}

              {/* the two switches decide which real bottles are found */}
              <div className="pairing-switches">
                <div className="pairing-switch" role="group" aria-label="Kind of bottles">
                  <button className={mode === 'GEMS' ? 'on' : ''} onClick={() => changeMode('GEMS')}>
                    Hidden gems
                  </button>
                  <button className={mode === 'CLASSICS' ? 'on' : ''} onClick={() => changeMode('CLASSICS')}>
                    Classics
                  </button>
                </div>
                <div className="pairing-switch" role="group" aria-label="Where to buy">
                  <button className={market === 'SE' ? 'on' : ''} onClick={() => changeMarket('SE')}>
                    🇸🇪 In Sweden
                  </button>
                  <button className={market === 'ANY' ? 'on' : ''} onClick={() => changeMarket('ANY')}>
                    🌍 Worldwide
                  </button>
                </div>
              </div>

              {/* the chat knows the dish and the bottles, so you can ask about them */}
              <WineGuide
                key={`${result.dish}-${result.kind}`}
                heading="Ask the sommelier"
                intro="Ask about these wines, a cheaper option or something completely different."
                suggestions={['Cheaper options', 'Something red instead', 'One wine for the whole dinner']}
                placeholder="Is there a cheaper option?"
                context={`We are eating ${result.kind}${result.dish ? ` (${result.dish})` : ''}. The suggested wines are ${result.wines
                  .map((wine) => wine.style)
                  .join(', ')}.`}
              />

              {/* the cards for the clicked bottle */}
              {picked && (
                <section className="pairing-cards">
                  <span className="pairing-match">{MATCH_LABELS[picked.rank]}</span>
                  <h3 className="pairing-style">{picked.style}</h3>
                  <p className="pairing-why">{picked.why}</p>

                  {finding === pickedKey && (
                    <p className="pairing-wait">Finding real bottles in wine reviews. This can take about 15 seconds.</p>
                  )}
                  {pickedBottles && pickedBottles.bottles.length === 0 && (
                    <p className="pairing-empty">
                      No bottles with a trusted review were found. Try the other switch or ask the sommelier.
                    </p>
                  )}
                  {pickedBottles && pickedBottles.bottles.length > 0 && (
                    <>
                      <div className="wine-labels pairing-bottles">
                        {pickedBottles.bottles.map((bottle) => (
                          <BottleLabel key={bottle.rank} bottle={bottle} currency={pickedBottles.currency} />
                        ))}
                      </div>
                      <p className="pairing-disclaimer">
                        Picked by our AI sommelier from published wine reviews. Prices and vintages change, so check
                        the label before you buy.
                      </p>
                    </>
                  )}

                  {findError && <p className="pairing-error">{findError}</p>}
                </section>
              )}
            </>
          )}
        </section>
      )}
    </div>
  )
}
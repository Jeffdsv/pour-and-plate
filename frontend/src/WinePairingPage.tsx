import { useEffect, useRef, useState, type CSSProperties, type FormEvent } from 'react'
import { Link } from 'react-router'
import DishArt, { DishArtDefs, KindArt } from './DishArt'
import BottleFinder from './BottleFinder'
import { useLoggedIn } from './session'
import SommelierLoading from './SommelierLoading'
import { rememberedChoice, type BottleChoice } from './bottleChoice'
import WineGuide from './WineGuide'
import { explainWineWords } from './wineWords'
import {
  askPairing,
  fetchDishes,
  fetchPairing,
  fetchPreference,
    MATCH_LABELS,
  type PairingDish,
  type PairingWine,
  type PairingWines,
  type WineColour,
  type WinePreference,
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

// the three choices next to the bottles
const PREFERENCES: { value: WinePreference; name: string }[] = [
  { value: 'SUGGESTED', name: 'Our pick' },
  { value: 'WHITE', name: 'Whites' },
  { value: 'RED', name: 'Reds' },
]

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
  // a visitor can look at saved wines, a new ai search needs an account
  const loggedIn = useLoggedIn()
  const [dishes, setDishes] = useState<PairingDish[]>([])
  const [openDish, setOpenDish] = useState<number | null>(null)
  const [pickedKind, setPickedKind] = useState<number | null>(null)
  const [result, setResult] = useState<PairingWines | null>(null)
  const [text, setText] = useState('')
  // kind is quick from the database, ask can wait for the ai
  const [loading, setLoading] = useState<'kind' | 'ask' | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [ring, setRing] = useState<Ring | null>(null)
  // our pick, or three whites or three reds, the last two are kept once they are loaded
  const [preference, setPreference] = useState<WinePreference>('SUGGESTED')
  const [colourWines, setColourWines] = useState<Partial<Record<WinePreference, PairingWines>>>({})
  const [colourLoading, setColourLoading] = useState<'look' | 'search' | null>(null)
  const [colourError, setColourError] = useState<string | null>(null)
  // hidden gems or classics and where to buy, shared by the bottle finder and the sommelier chat
  const [bottleChoice, setBottleChoice] = useState<BottleChoice>(rememberedChoice)
  // the bottle that was clicked, by its rank
  const [pickedWine, setPickedWine] = useState<number | null>(null)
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

  // new wines on the page, so no bottle is picked, our pick is shown and no whites or reds are loaded
  function showWines(wines: PairingWines) {
    setResult(wines)
    setPickedWine(null)
    setPreference('SUGGESTED')
    setColourWines({})
    setColourError(null)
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
    // a visitor sees a log in link instead, pressing enter does nothing
    if (!loggedIn) {
      return
    }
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

  function pickWine(wine: PairingWine) {
    setPickedWine(wine.rank)
  }

  // whites or reds: a free look first, the search only comes from its own button
  async function choosePreference(next: WinePreference) {
    setPreference(next)
    setPickedWine(null)
    setColourError(null)
    if (next === 'SUGGESTED' || colourWines[next] || !result || result.kindId === null) {
      return
    }
    await loadColour(result.kindId, next, false)
  }

  async function loadColour(kindId: number, next: WinePreference, search: boolean) {
    setColourLoading(search ? 'search' : 'look')
    try {
      const wines = await fetchPreference(kindId, next, search)
      setColourWines((previous) => ({ ...previous, [next]: wines }))
      // a search that found nothing trusted says so, instead of showing the same button again
      if (search && wines.wines.length === 0) {
        const name = next === 'WHITE' ? 'whites' : 'reds'
        setColourError(`The sommelier could not find three ${name} in trusted wine sources for this dish.`)
      }
    } catch (failure) {
      setColourError(failure instanceof Error ? failure.message : 'Something went wrong. Try again.')
    } finally {
      setColourLoading(null)
    }
  }

  // the wines on the shelf right now, our pick or the whites or reds
  const shown = preference === 'SUGGESTED' ? result : (colourWines[preference] ?? null)
  const picked = shown?.wines.find((wine) => wine.rank === pickedWine) ?? null
  const colourName = preference === 'WHITE' ? 'whites' : 'reds'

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
        {loggedIn ? (
          <button type="submit" disabled={loading !== null || text.trim() === ''}>
            Find wine
          </button>
        ) : (
          <Link to="/login" className="pairing-login">
            Log in to ask
          </Link>
        )}
      </form>
      {loading === 'ask' && (
        <SommelierLoading
          lines={['The sommelier is thinking about your dish...', 'Reading about food and wine...', 'Picking three wines...']}
        />
      )}
      {error && <p className="pairing-error">{error}</p>}

      {result && loading === null && (
        <section className="pairing-result">
          <h2 className="pairing-result-title">{result.dish ? `${result.dish} · ${result.kind}` : result.kind}</h2>

          {result.wines.length === 0 ? (
            <p className="pairing-empty">
              The sommelier could not find this dish in trusted wine sources. Try writing it another way.
            </p>
          ) : (
            <>
              {/* our pick, three whites or three reds, centred above the bottles */}
              <div className="pairing-prefer" role="group" aria-label="Prefer">
                <em>Prefer</em>
                {PREFERENCES.map((option) => (
                  <button
                    key={option.value}
                    className={preference === option.value ? 'on' : ''}
                    onClick={() => choosePreference(option.value)}
                  >
                    {option.name}
                  </button>
                ))}
              </div>

              <div className="pairing-shelf">
                {/* the wines on the shelf, best match first */}
                <div className="pairing-shelf-main">
                  {shown && shown.wines.length > 0 && (
                    <div className="wine-rack pairing-rack" role="group" aria-label="Suggested wines">
                      {shown.wines.map((wine) => (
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
                  )}

                  {colourLoading === 'look' && <p className="pairing-wait">Looking in the cellar...</p>}
                  {colourLoading === 'search' && (
                    <SommelierLoading
                      lines={[`Looking for ${colourName} for this dish...`, 'Reading about food and wine...', 'Picking three...']}
                    />
                  )}
                  {/* no whites or reds saved yet, so the only way on is a button that says what it costs */}
                  {preference !== 'SUGGESTED' && shown && shown.wines.length === 0 && colourLoading === null && !colourError && (
                    <div className="pairing-search">
                      <p>No {colourName} saved for this dish yet.</p>
                      {loggedIn ? (
                        <>
                          <button className="pairing-go" onClick={() => result.kindId !== null && loadColour(result.kindId, preference, true)}>
                            Find three {colourName}
                          </button>
                          <span className="pairing-cost">uses 1 of 5 today</span>
                        </>
                      ) : (
                        <Link to="/login" className="pairing-go">
                          Log in to ask the sommelier
                        </Link>
                      )}
                    </div>
                  )}
                  {colourError && <p className="pairing-error">{colourError}</p>}
                </div>

              </div>

              {/* short tips for the wine words in the styles, like off dry or oaked */}
              {shown && (
                <div className="pairing-tips">
                  {explainWineWords(shown.wines.map((wine) => wine.style)).map((tip) => (
                    <p key={tip}>
                      <em>{tip}</em>
                    </p>
                  ))}
                </div>
              )}
              {shown && shown.wines.length > 0 && pickedWine === null && (
                <p className="pairing-hint">Click a bottle to see good ones to buy.</p>
              )}
              {shown && shown.wines.length > 0 && (
                <p className="pairing-disclaimer">Suggestions from our AI sommelier can contain mistakes. Always check the linked source before you buy.</p>
              )}

              {/* the clicked wine and its real bottles, right under the bottles */}
              {picked && result.kindId !== null && (
                <BottleFinder
                  key={`${result.kindId}-${preference}`}
                  kindId={result.kindId}
                  preference={preference}
                  wine={picked}
                  choice={bottleChoice}
                  onChoice={setBottleChoice}
                />
              )}

              {/* the chat knows the dish and the bottles, so you can ask about them */}
              <WineGuide
                key={`${result.dish}-${result.kind}`}
                heading="Ask the sommelier"
                intro="Ask about these wines, a cheaper option or something completely different."
                suggestions={['Cheaper options', 'Something red instead', 'One wine for the whole dinner']}
                placeholder="Is there a cheaper option?"
                context={
                  `We are eating ${result.kind}${result.dish ? ` (${result.dish})` : ''}. ` +
                  `The suggested wines are ${(shown ?? result).wines.map((wine) => wine.style).join(', ')}.` +
                  (picked ? ` I am looking at ${picked.style}.` : '')
                }
                choice={bottleChoice}
              />

            </>
          )}
        </section>
      )}
    </div>
  )
}
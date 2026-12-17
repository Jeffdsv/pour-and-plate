import { useEffect, useState } from 'react'
import BottleLabel from './BottleLabel'
import {
  fetchBottles,
  MATCH_LABELS,
  type BottleMarket,
  type BottleMode,
  type PairingBottles,
  type PairingWine,
} from './wine'

// what the user is looking for, asked once and remembered in this browser
interface Choice {
  mode: BottleMode
  market: BottleMarket
}

const CHOICE_KEY = 'pairing-bottle-choice'

const MODE_NAMES: Record<BottleMode, string> = { GEMS: 'Hidden gems', CLASSICS: 'Classics' }
const MARKET_NAMES: Record<BottleMarket, string> = { SE: '🇸🇪 In Sweden', ANY: '🌍 Worldwide' }

// reads the remembered choice, storage can be turned off so a failure just means no choice yet
function rememberedChoice(): Choice | null {
  try {
    const saved = JSON.parse(localStorage.getItem(CHOICE_KEY) ?? 'null') as Choice | null
    if (saved && saved.mode in MODE_NAMES && saved.market in MARKET_NAMES) {
      return saved
    }
  } catch {
    // a broken or blocked storage is the same as no choice
  }
  return null
}

function rememberChoice(choice: Choice) {
  try {
    localStorage.setItem(CHOICE_KEY, JSON.stringify(choice))
  } catch {
    // nothing to do, the choice still works until the page reloads
  }
}

// the clicked wine with its real bottles: the question first, then a free look, then a search only on a button
export default function BottleFinder({ kindId, wine }: { kindId: number; wine: PairingWine }) {
  const [choice, setChoice] = useState<Choice | null>(rememberedChoice)
  const [draft, setDraft] = useState<Choice>(() => choice ?? { mode: 'GEMS', market: 'SE' })
  const [asking, setAsking] = useState(choice === null)
  // everything looked up so far, by wine and choice, so going back costs nothing
  const [results, setResults] = useState<Record<string, PairingBottles>>({})
  const [searching, setSearching] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)

  const key = choice ? `${wine.rank}-${choice.mode}-${choice.market}` : null
  const result = key ? results[key] : undefined
  const looking = !asking && key !== null && !result && error === null

  // a free look in the database when the wine or the choice changes
  useEffect(() => {
    if (!looking || !choice || !key) {
      return
    }
    let stale = false
    fetchBottles(kindId, wine.rank, choice.mode, choice.market, false)
      .then((found) => {
        if (!stale) {
          setResults((previous) => ({ ...previous, [key]: found }))
        }
      })
      .catch(() => {
        if (!stale) {
          setError('Could not load the bottles. Try again.')
        }
      })
    return () => {
      stale = true
    }
  }, [looking, choice, key, kindId, wine.rank])

  function confirm() {
    setChoice(draft)
    rememberChoice(draft)
    setAsking(false)
    setError(null)
  }

  function change() {
    if (choice) {
      setDraft(choice)
    }
    setAsking(true)
  }

  // the only place that uses one of the daily questions
  async function search() {
    if (!choice || !key) {
      return
    }
    setSearching(key)
    setError(null)
    try {
      const found = await fetchBottles(kindId, wine.rank, choice.mode, choice.market, true)
      setResults((previous) => ({ ...previous, [key]: found }))
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : 'Something went wrong. Try again.')
    } finally {
      setSearching(null)
    }
  }

  return (
    <section className="pairing-cards">
      <span className="pairing-match">{MATCH_LABELS[wine.rank]}</span>
      <h3 className="pairing-style">{wine.style}</h3>
      <p className="pairing-why">{wine.why}</p>

      {asking && (
        <div className="pairing-question">
          <h4>What are you looking for?</h4>
          <div className="pairing-switches">
            <div className="pairing-switch" role="group" aria-label="Kind of bottles">
              {(Object.keys(MODE_NAMES) as BottleMode[]).map((mode) => (
                <button
                  key={mode}
                  className={draft.mode === mode ? 'on' : ''}
                  onClick={() => setDraft({ ...draft, mode })}
                >
                  {MODE_NAMES[mode]}
                </button>
              ))}
            </div>
            <div className="pairing-switch" role="group" aria-label="Where to buy">
              {(Object.keys(MARKET_NAMES) as BottleMarket[]).map((market) => (
                <button
                  key={market}
                  className={draft.market === market ? 'on' : ''}
                  onClick={() => setDraft({ ...draft, market })}
                >
                  {MARKET_NAMES[market]}
                </button>
              ))}
            </div>
          </div>
          <button className="pairing-go" onClick={confirm}>
            Show bottles
          </button>
        </div>
      )}

      {!asking && choice && (
        <p className="pairing-choice">
          {MODE_NAMES[choice.mode]} · {MARKET_NAMES[choice.market]} ·{' '}
          <button className="pairing-change" onClick={change}>
            change
          </button>
        </p>
      )}

      {looking && <p className="pairing-wait">Looking in the cellar...</p>}

      {!asking && result && !result.searched && searching !== key && (
        <div className="pairing-search">
          <p>No saved bottles for this yet. The sommelier can read wine reviews and find three for you.</p>
          <button className="pairing-go" onClick={search}>
            Search wine reviews (uses 1 of 40 today)
          </button>
        </div>
      )}

      {!asking && searching === key && (
        <p className="pairing-wait">The sommelier is reading wine reviews. This can take about 15 seconds.</p>
      )}

      {!asking && result?.searched && result.bottles.length === 0 && (
        <p className="pairing-empty">No bottles with a trusted review were found. Try another choice.</p>
      )}

      {!asking && result?.searched && result.bottles.length > 0 && (
        <>
          <div className="wine-labels pairing-bottles">
            {result.bottles.map((bottle) => (
              <BottleLabel key={bottle.rank} bottle={bottle} currency={result.currency} />
            ))}
          </div>
          <p className="pairing-disclaimer">
            Picked by our AI sommelier from published wine reviews. Prices and vintages change, so check the label
            before you buy.
          </p>
        </>
      )}

      {error && <p className="pairing-error">{error}</p>}
    </section>
  )
}
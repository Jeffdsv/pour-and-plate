import { useEffect, useState, type ReactElement } from 'react'
import BottleLabel from './BottleLabel'
import SommelierLoading from './SommelierLoading'
import {
  fetchBottles,
  MATCH_LABELS,
  type BottleMarket,
  type BottleMode,
  type PairingBottles,
  type PairingWine,
  type WinePreference,
} from './wine'

// what the user is looking for, remembered in this browser
interface Choice {
  mode: BottleMode
  market: BottleMarket
}

const CHOICE_KEY = 'pairing-bottle-choice'

// thin gold line icons, drawn in the colour of the text around them
const GemIcon = () => (
  <svg viewBox="0 0 24 24" aria-hidden="true">
    <path d="M6 4 H18 L22 9 L12 21 L2 9 Z" />
    <path d="M2 9 H22 M9 4 L7 9 L12 21 L17 9 L15 4" />
  </svg>
)

const MedalIcon = () => (
  <svg viewBox="0 0 24 24" aria-hidden="true">
    <circle cx="12" cy="9" r="6" />
    <circle cx="12" cy="9" r="3.5" />
    <path d="M8 14 L6 22 L9 20 L11 22 L12 15 M16 14 L18 22 L15 20 L13 22 L12 15" />
  </svg>
)

const FlagIcon = () => (
  <svg viewBox="0 0 24 24" aria-hidden="true">
    <rect x="2" y="5" width="20" height="14" rx="1" />
    <path d="M2 12 H22 M9 5 V19" />
  </svg>
)

const CompassIcon = () => (
  <svg viewBox="0 0 24 24" aria-hidden="true">
    <circle cx="12" cy="12" r="9" />
    <path d="M12 5 L14 12 L12 19 L10 12 Z" />
    <path d="M5 12 L12 10 L19 12 L12 14 Z" />
  </svg>
)

interface Option<T> {
  value: T
  name: string
  hint?: string
  icon: () => ReactElement
}

const MODES: Option<BottleMode>[] = [
  { value: 'GEMS', name: 'Hidden gems', hint: 'Small estates, great value', icon: GemIcon },
  { value: 'CLASSICS', name: 'Classics', hint: 'Fair prices for great rated wines', icon: MedalIcon },
]

const MARKETS: Option<BottleMarket>[] = [
  { value: 'SE', name: 'In Sweden', icon: FlagIcon },
  { value: 'ANY', name: 'Anywhere', icon: CompassIcon },
]

// the remembered choice, storage can be turned off so a failure just gives the default
function rememberedChoice(): Choice {
  try {
    const saved = JSON.parse(localStorage.getItem(CHOICE_KEY) ?? 'null') as Choice | null
    if (saved && MODES.some((m) => m.value === saved.mode) && MARKETS.some((m) => m.value === saved.market)) {
      return saved
    }
  } catch {
    // a broken or blocked storage is the same as no choice
  }
  return { mode: 'GEMS', market: 'SE' }
}

function rememberChoice(choice: Choice) {
  try {
    localStorage.setItem(CHOICE_KEY, JSON.stringify(choice))
  } catch {
    // nothing to do, the choice still works until the page reloads
  }
}

// one row of two choices, the picked one is gold
function Choices<T extends string>({ options, value, onPick }: { options: Option<T>[]; value: T; onPick: (v: T) => void }) {
  return (
    <div className="pairing-options">
      {options.map((option) => (
        <button
          key={option.value}
          className={`pairing-option${value === option.value ? ' on' : ''}`}
          onClick={() => onPick(option.value)}
        >
          <option.icon />
          <span>
            <span className="pairing-option-name">{option.name}</span>
            {option.hint && <span className="pairing-option-hint">{option.hint}</span>}
          </span>
        </button>
      ))}
    </div>
  )
}

// the clicked wine and real bottles to buy: a free look for every choice, a search only on the gold button
export default function BottleFinder({
  kindId,
  preference,
  wine,
}: {
  kindId: number
  preference: WinePreference
  wine: PairingWine
}) {
  const [choice, setChoice] = useState<Choice>(rememberedChoice)
  // everything looked up so far, by wine and choice, so going back costs nothing
  const [results, setResults] = useState<Record<string, PairingBottles>>({})
  const [searching, setSearching] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)

  const key = `${wine.rank}-${choice.mode}-${choice.market}`
  const result = results[key]
  const looking = !result && error === null

  // a free look in the database when the wine or the choice changes
  useEffect(() => {
    if (!looking) {
      return
    }
    let stale = false
    fetchBottles(kindId, preference, wine.rank, choice.mode, choice.market, false)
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
  }, [looking, key, kindId, preference, wine.rank, choice])

  function pick(next: Choice) {
    setChoice(next)
    rememberChoice(next)
    setError(null)
  }

  // the only place that uses one of the daily questions
  async function pour() {
    setSearching(key)
    setError(null)
    try {
      const found = await fetchBottles(kindId, preference, wine.rank, choice.mode, choice.market, true)
      setResults((previous) => ({ ...previous, [key]: found }))
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : 'Something went wrong. Try again.')
    } finally {
      setSearching(null)
    }
  }

  return (
    <section className="pairing-finder">
      <span className="pairing-match">{MATCH_LABELS[wine.rank]}</span>
      <h3 className="pairing-style">{wine.style}</h3>
      <p className="pairing-why">{wine.why}</p>
      {wine.sourceUrl && (
        <a className="pairing-source" href={wine.sourceUrl} target="_blank" rel="noopener noreferrer">
          Source: {wine.site} ↗
        </a>
      )}

      <p className="pairing-finder-question">Would you like tips on {wine.style} bottles to buy?</p>
      <Choices options={MODES} value={choice.mode} onPick={(mode) => pick({ ...choice, mode })} />
      <Choices options={MARKETS} value={choice.market} onPick={(market) => pick({ ...choice, market })} />

      {looking && <p className="pairing-wait">Looking in the cellar...</p>}

      {result && !result.searched && searching !== key && (
        <div className="pairing-search">
          <button className="pairing-go" onClick={pour}>
            Pour me three
          </button>
          <span className="pairing-cost">uses 1 of 40 today</span>
        </div>
      )}

      {searching === key && <SommelierLoading />}

      {result?.searched && result.bottles.length === 0 && (
        <p className="pairing-empty">No bottles with a trusted review were found. Try another choice.</p>
      )}

      {result?.searched && result.bottles.length > 0 && (
        <>
          <div className="wine-labels pairing-bottles">
            {result.bottles.map((bottle) => (
              <BottleLabel key={bottle.rank} bottle={bottle} currency={result.currency} />
            ))}
          </div>
          <p className="pairing-disclaimer">
            Picked by our AI sommelier from published wine reviews. Prices change, so check the label before you buy.
          </p>
        </>
      )}

      {error && <p className="pairing-error">{error}</p>}
    </section>
  )
}
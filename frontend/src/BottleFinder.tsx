import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { useLoggedIn } from './session'
import BottleLabel from './BottleLabel'
import ChoicePicker from './ChoicePicker'
import SommelierLoading from './SommelierLoading'
import { rememberChoice, type BottleChoice } from './bottleChoice'
import {
  fetchBottles,
  MATCH_LABELS,
  type PairingBottles,
  type PairingWine,
  type WinePreference,
} from './wine'

// the style without the part in brackets, Syrah (cool climate, e.g. France) becomes Syrah
function shortName(style: string): string {
  return style.replace(/\s*\(.*\)\s*$/, '')
}

// the clicked wine and real bottles to buy: a free look for every choice, a search only on the gold button
// the choice lives on the page, so the sommelier chat knows it too
export default function BottleFinder({
  kindId,
  preference,
  wine,
  choice,
  onChoice,
}: {
  kindId: number
  preference: WinePreference
  wine: PairingWine
  choice: BottleChoice
  onChoice: (choice: BottleChoice) => void
}) {
  // a visitor can look at saved bottles, a new search needs an account
  const loggedIn = useLoggedIn()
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

  function pick(next: BottleChoice) {
    onChoice(next)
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

      <p className="pairing-finder-question">Would you like tips on {shortName(wine.style)} bottles to buy?</p>
      <ChoicePicker choice={choice} onChoice={pick} />

      {looking && <p className="pairing-wait">Looking in the cellar...</p>}

      {result && !result.searched && searching !== key && (
        <div className="pairing-search">
          {loggedIn ? (
            <>
              <button className="pairing-go" onClick={pour}>
                Pour me three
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
            Picked by our AI sommelier from published wine reviews. It can make mistakes and prices change, so
            check the linked review before you buy.
          </p>
        </>
      )}

      {error && <p className="pairing-error">{error}</p>}
    </section>
  )
}
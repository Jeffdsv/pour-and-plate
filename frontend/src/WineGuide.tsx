import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link } from 'react-router'
import { useLoggedIn } from './session'
import GemLabel from './GemLabel'
import { askGuide, type Currency, type GemRegion, type GuideTurn } from './wine'
import SommelierLoading from './SommelierLoading'
import type { BottleChoice } from './bottleChoice'

// ideas for people who do not know what to ask
const SUGGESTIONS = [
  'Something light for fish',
  'A bold red under 200 kr',
  'Surprise me with a hidden gem',
  'Like Pinot Noir, but cheaper',
]

// how many earlier messages are sent along, the backend only uses the last six anyway
const HISTORY = 6

// one message on the screen, guide messages can bring labels with them
interface Turn extends GuideTurn {
  gems?: GemRegion[]
  currency?: Currency
}

// texts and context the page can change, the gems page uses the defaults
interface WineGuideProps {
  heading?: string
  intro?: string
  suggestions?: string[]
  placeholder?: string
  // sent along with every question but never shown, like which dish we are eating
  context?: string
  // hidden gems or classics and sweden or anywhere, the guide searches for that kind of wine
  choice?: BottleChoice
}

// the most the backend accepts in one question
const MAX_MESSAGE = 500

// the ai guide box: chips to start, a short chat, and the labels the guide suggests
export default function WineGuide({
  heading = 'Ask the guide',
  intro = 'Tell it what you like, what you are eating or what you can spend. It knows the hidden gems.',
  suggestions = SUGGESTIONS,
  placeholder = 'A fresh white for a summer evening',
  context,
  choice,
}: WineGuideProps) {
  // only a logged in user can ask, every question costs money
  const loggedIn = useLoggedIn()
  const [turns, setTurns] = useState<Turn[]>([])
  const [text, setText] = useState('')
  const [sending, setSending] = useState(false)
  const [error, setError] = useState<string | null>(null)

  // the bottom of the chat, so the newest message glides into view
  const endRef = useRef<HTMLDivElement>(null)

  // sends a question with the last messages, so follow up questions make sense
  async function send(question: string) {
    const trimmed = question.trim()
    if (trimmed === '' || sending) {
      return
    }
    const history: GuideTurn[] = turns.slice(-HISTORY).map((turn) => ({ role: turn.role, text: turn.text }))

    setTurns((previous) => [...previous, { role: 'user', text: trimmed }])
    setText('')
    setSending(true)
    setError(null)
    try {
      const message = context ? `${trimmed}\n\n${context}`.slice(0, MAX_MESSAGE) : trimmed
      const answer = await askGuide(message, history, choice?.mode, choice?.market)
      setTurns((previous) => [
        ...previous,
        { role: 'guide', text: answer.reply, gems: answer.gems, currency: answer.currency },
      ])
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : 'Something went wrong. Try again.')
    } finally {
      setSending(false)
    }
  }

  function submit(event: FormEvent) {
    event.preventDefault()
    send(text)
  }

  // when a message is added, glide down to it
  useEffect(() => {
    if (turns.length > 0) {
      endRef.current?.scrollIntoView({ behavior: 'smooth', block: 'nearest' })
    }
  }, [turns.length, sending])

  return (
    <section className="wine-guide">
      <div className="wine-guide-head">
        <h2>
          <em>{heading}</em>
        </h2>
        <p>{intro}</p>
      </div>

      {loggedIn && turns.length === 0 && (
        <div className="wine-chips">
          {suggestions.map((suggestion) => (
            <button key={suggestion} type="button" className="wine-chip" onClick={() => send(suggestion)}>
              {suggestion}
            </button>
          ))}
        </div>
      )}

      {turns.length > 0 && (
        <div className="wine-chat">
          {turns.map((turn, index) => (
            <div key={index} className="wine-turn">
              <p className={`wine-bubble ${turn.role}`}>{turn.text}</p>
              {turn.gems && turn.gems.length > 0 && turn.currency && (
                <div className="wine-labels wine-guide-labels">
                  {turn.gems.map((gem) => (
                    <GemLabel key={gem.id} gem={gem} currency={turn.currency!} />
                  ))}
                </div>
              )}
            </div>
          ))}
          {sending && (
            <SommelierLoading
              lines={[
                'The sommelier is looking through the cellar...',
                'Reading the wine reviews...',
                'Writing your answer...',
              ]}
            />
          )}
        </div>
      )}

      {error && <p className="wine-guide-error">{error}</p>}

      {/* a visitor gets a way to log in instead of the question box */}
      {!loggedIn && (
        <Link to="/login" className="pairing-go wine-guide-login">
          Log in to ask the sommelier
        </Link>
      )}

      {loggedIn && (
        <form className="wine-ask" onSubmit={submit}>
          <input
            type="text"
            maxLength={500}
            placeholder={placeholder}
            value={text}
            onChange={(event) => setText(event.target.value)}
            aria-label="Ask the wine guide"
          />
          <button type="submit" className="wine-apply" disabled={sending}>
            Ask
          </button>
        </form>
      )}
      <p className="wine-guide-disclaimer">
        Suggestions from our AI sommelier can contain mistakes. Always check the linked source before you buy.
      </p>
      <div ref={endRef} />
    </section>
  )
}
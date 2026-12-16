import { formatAmount, type Currency, type PairingBottle } from './wine'

// one real bottle drawn as a wine label, the same look as the gem labels
export default function BottleLabel({ bottle, currency }: { bottle: PairingBottle; currency: Currency }) {
  return (
    <article className="wine-label">
      {bottle.source === 'AI' && (
        <span className="wine-ai-tag" title="Found by the AI sommelier">
          AI
        </span>
      )}
      <p className="wine-label-top">{[bottle.country, bottle.region].filter(Boolean).join(' · ')}</p>
      <h3 className="wine-label-name">{bottle.wine}</h3>
      <span className="wine-label-tag">{bottle.producer}</span>
      <p className="wine-label-why">{bottle.why}</p>

      <ul className="wine-producers">
        <li>
          <span className="wine-producer-name">Price</span>
          <span className={`wine-producer-price${bottle.price === null ? ' unknown' : ''}`}>
            {formatAmount(bottle.price, currency)}
          </span>
        </li>
      </ul>

      {/* the review the bottle came from, opens in a new tab */}
      <a className="wine-label-source" href={bottle.sourceUrl} target="_blank" rel="noopener noreferrer">
        Read the review on {bottle.site} ↗
      </a>
    </article>
  )
}
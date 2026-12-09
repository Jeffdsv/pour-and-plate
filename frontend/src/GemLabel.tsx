import { formatPrice, type Currency, type GemRegion } from './wine'

// one wine label, design A: country and grapes small, the region big, then the story and producers
export default function GemLabel({ gem, currency }: { gem: GemRegion; currency: Currency }) {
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
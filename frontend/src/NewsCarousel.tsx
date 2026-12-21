import { useState, type CSSProperties } from 'react'
import { sourceColour, type NewsItem } from './news'

// a simple line drawing for each news site, in the colour of the site
// restaurant news gets a plate with knife and fork, hospitality news a serving bell, wine news a glass
function NewsArt({ source }: { source: string }) {
  if (source === 'Decanter') {
    return (
      <svg viewBox="0 0 120 160" className="news-art" aria-hidden="true">
        <path d="M30 14h60c0 34-8 58-30 62-22-4-30-28-30-62z" />
        <path d="M33 40c14 6 40 6 54 0" />
        <path d="M60 76v58M38 146h44" />
        <path d="M44 52c6 10 12 14 20 14" className="news-art-soft" />
      </svg>
    )
  }
  if (source === 'Besöksliv') {
    return (
      <svg viewBox="0 0 160 160" className="news-art" aria-hidden="true">
        <path d="M24 112a56 56 0 0 1 112 0z" />
        <path d="M14 112h132M74 56a6 6 0 0 1 12 0" />
        <path d="M24 124h112" />
        <path d="M48 96c4-14 14-24 28-28" className="news-art-soft" />
      </svg>
    )
  }
  return (
    <svg viewBox="0 0 180 160" className="news-art" aria-hidden="true">
      <circle cx="90" cy="80" r="52" />
      <circle cx="90" cy="80" r="36" className="news-art-soft" />
      <path d="M22 30v40c0 8 4 12 8 12v54M14 30v28c0 6 4 10 8 10M30 30v28c0 6-4 10-8 10" />
      <path d="M158 30c-10 6-14 24-14 44h14v62" />
    </svg>
  )
}

// a date like 21 Dec
function shortDate(date: string): string {
  return new Date(date).toLocaleDateString('en-GB', { day: 'numeric', month: 'short' })
}

// the newest headlines one at a time, like the front page of a newspaper
// the bar under a story is its timer, when it is full the next story comes, hovering stops it
export default function NewsCarousel({ stories }: { stories: NewsItem[] }) {
  const [active, setActive] = useState(0)
  const [paused, setPaused] = useState(false)

  const story = stories[active]
  const next = () => setActive((current) => (current + 1) % stories.length)
  const previous = () => setActive((current) => (current - 1 + stories.length) % stories.length)

  return (
    <div
      className="news-carousel"
      style={{ '--source': sourceColour(story.source) } as CSSProperties}
      onMouseEnter={() => setPaused(true)}
      onMouseLeave={() => setPaused(false)}
    >
      {/* the key makes the story fade in again every time it changes */}
      <a key={story.url} className="news-story" href={story.url} target="_blank" rel="noopener noreferrer">
        <span className="news-story-top">
          <span className="news-source">{story.source}</span>
          <span className="news-date">{shortDate(story.date)}</span>
          <span className="news-count" aria-hidden="true">
            {String(active + 1).padStart(2, '0')} / {String(stories.length).padStart(2, '0')}
          </span>
        </span>
        <span className="news-body">
          <span className="news-title">{story.title}</span>
          <NewsArt source={story.source} />
        </span>
        <span className="news-read">
          Read on {story.source} <span className="news-arrow">→</span>
        </span>
      </a>

      {/* arrows to step through the stories, and one bar per story that fills up */}
      <div className="news-controls">
        <button type="button" className="news-step" aria-label="Previous story" onClick={previous}>
          ←
        </button>
        <div className="news-bars" role="tablist" aria-label="Top stories">
          {stories.map((item, index) => (
            <button
              key={item.url}
              type="button"
              role="tab"
              aria-selected={index === active}
              aria-label={`Story ${index + 1}: ${item.title}`}
              className="news-bar"
              onClick={() => setActive(index)}
            >
              {index === active && (
                <span
                  key={active}
                  className="news-bar-fill"
                  style={{ animationPlayState: paused ? 'paused' : 'running' }}
                  onAnimationEnd={next}
                />
              )}
              {index < active && <span className="news-bar-done" />}
            </button>
          ))}
        </div>
        <button type="button" className="news-step" aria-label="Next story" onClick={next}>
          →
        </button>
      </div>
    </div>
  )
}
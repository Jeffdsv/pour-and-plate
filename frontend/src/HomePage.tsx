import { useEffect, useState, type CSSProperties } from 'react'
import { Link } from 'react-router'
import { fetchNews, type NewsItem } from './news'
import NewsCarousel from './NewsCarousel'
import { fetchActivity, type FriendActivity } from './restaurants'
import './home.css'

// the three big doors at the top, each with a photo tinted in its own colour
// a photo that is missing just leaves the colour, so the page still looks right
const DOORS = [
  {
    to: '/map',
    name: 'Places',
    text: 'Our map of restaurants, cafés and bars',
    colour: 'var(--places)',
    photo: '/home/places.jpg',
  },
  {
    to: '/wine',
    name: 'Wine',
    text: 'Hidden gems and food pairing',
    colour: 'var(--wine)',
    photo: '/wine/pouring.jpg',
  },
  {
    to: '/beer',
    name: 'Beer',
    text: 'Styles and brewing notes · coming soon',
    colour: 'var(--beer)',
    photo: '/home/beer.jpg',
  },
]

// the boxes beside the big story, each one becomes its own page later
const BOXES = [
  {
    name: 'New restaurants',
    text: 'Opened lately near you',
    colour: 'var(--places-light)',
  },
  {
    name: 'Best lunch in Stockholm',
    text: 'Our picks',
    colour: 'var(--wine-light)',
  },
  {
    name: 'Michelin in Sweden',
    text: 'Stars and Bib Gourmand',
    colour: 'var(--beer-light)',
  },
]

// a date like 15 Dec
function shortDate(date: string): string {
  return new Date(date).toLocaleDateString('en-GB', {
    day: 'numeric',
    month: 'short',
  })
}

// the start page: three doors, the big story with boxes, the latest news and what friends did lately
export default function HomePage({ loggedIn }: { loggedIn: boolean }) {
  // null while loading, an empty list when there is no news yet
  const [news, setNews] = useState<NewsItem[] | null>(null)
  const [activity, setActivity] = useState<FriendActivity[]>([])

  // the newest headlines, a broken feed just shows no news
  useEffect(() => {
    fetchNews(9)
      .then(setNews)
      .catch(() => setNews([]))
  }, [])

  // only a logged in user has friends to show
  useEffect(() => {
    if (!loggedIn) {
      return
    }
    fetchActivity()
      .then((rows) => setActivity(rows.slice(0, 5)))
      .catch(() => setActivity([]))
  }, [loggedIn])

  // the three newest take turns at the top, the rest are listed under latest
  const top = (news ?? []).slice(0, 3)
  const latest = (news ?? []).slice(3)
  // every site that has a headline on the page, named under the news
  const sources = [...new Set((news ?? []).map((item) => item.source))]

  return (
    <div className="home">
      {/* the three doors, as wide as the content under them */}
      <nav className="home-doors" aria-label="Parts of the app">
        {DOORS.map((door) => (
          <Link
            key={door.to}
            to={door.to}
            className="home-door"
            style={
              {
                '--door': door.colour,
                '--photo': `url(${door.photo})`,
              } as CSSProperties
            }
          >
            <span className="home-door-arrow" aria-hidden="true">
              →
            </span>
            <span className="home-door-name">{door.name}</span>
            <span className="home-door-text">{door.text}</span>
          </Link>
        ))}
      </nav>

      <div className="home-content">
        {/* the big story with the boxes beside it */}
        <section className="home-news">
          <h2>News</h2>
          <div className="home-news-grid">
            {top.length > 0 ? (
              <NewsCarousel stories={top} />
            ) : (
              <div className="news-carousel news-empty">
                <span className="news-title">{news === null ? 'Loading the news...' : 'The news is on its way'}</span>
              </div>
            )}
            <div className="home-boxes">
              {BOXES.map((box) => (
                <div key={box.name} className="home-box-card" style={{ '--box': box.colour } as CSSProperties}>
                  <span className="home-box-photo" />
                  <span className="home-box-words">
                    <span className="home-box-name">{box.name}</span>
                    <span className="home-box-text">{box.text} · coming soon</span>
                  </span>
                </div>
              ))}
            </div>
          </div>
        </section>

        {/* the latest headlines as text under the story */}
        <section className="home-latest">
          <h2>Latest</h2>
          {latest.slice(0, 6).map((item) => (
            <a key={item.url} className="home-latest-item" href={item.url} target="_blank" rel="noopener noreferrer">
              <span className="home-latest-title">{item.title} →</span>
              <span className="home-latest-meta">
                {item.source} · {shortDate(item.date)}
              </span>
            </a>
          ))}
          {/* the sites the headlines come from, every headline opens the full story on their site */}
          {sources.length > 0 && (
            <p className="home-news-note">
              Headlines from {sources.join(', ')}. Every headline opens the full story on their site.
            </p>
          )}
        </section>

        {/* what my friends did lately, only when logged in */}
        {loggedIn && (
          <section className="home-friends">
            <h2>Friends lately</h2>
            {activity.length === 0 && <p className="home-empty">Nothing from your friends yet.</p>}
            {activity.map((row) => (
              <p key={`${row.id}-${row.displayName}`} className="home-activity">
                <span className="home-avatar">{row.displayName.charAt(0).toUpperCase()}</span>
                <span>
                  <b>{row.displayName}</b>{' '}
                  {row.status === 'VISITED'
                    ? `rated ${row.name}${row.score !== null ? ` ${row.score}/10` : ''}`
                    : `wants to go to ${row.name}`}
                </span>
              </p>
            ))}
          </section>
        )}
      </div>
    </div>
  )
}
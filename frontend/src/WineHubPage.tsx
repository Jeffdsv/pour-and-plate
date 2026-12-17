import { Link } from 'react-router'
import './wine.css'

// the start of the wine part, a vineyard behind two big doors
export default function WineHubPage() {
  return (
    <div className="wine wine-hub">
      <div className="wine-hub-hero">
        <h1 className="wine-hub-title">
          Find wine <em>worth opening</em>
        </h1>
        <p className="wine-hub-lead">Top estates and hidden regions, without paying for the name.</p>
      </div>

      <div className="wine-doors">
        <Link to="/wine/gems" className="wine-door">
          <div className="wine-door-photo" style={{ backgroundImage: 'url(/wine/bottles.jpg)' }} />
          <div className="wine-door-text">
            <span className="wine-eyebrow">Explore</span>
            <h2 className="wine-door-title">Find good wine</h2>
            <p className="wine-door-sub">Hidden gems from top estates, by colour and budget, with an AI guide.</p>
            <span className="wine-door-go">Start exploring →</span>
          </div>
        </Link>

        <Link to="/wine/pairing" className="wine-door">
          <div className="wine-door-photo" style={{ backgroundImage: 'url(/wine/pouring.jpg)' }} />
          <div className="wine-door-text">
            <span className="wine-eyebrow">Pair</span>
            <h2 className="wine-door-title">Food and wine</h2>
            <p className="wine-door-sub">Tell it what you are eating and get the right bottle.</p>
            <span className="wine-door-go">Find a match →</span>
          </div>
        </Link>
      </div>

      <p className="wine-credits">
        Photos by Jo Leonhardt, Ruben Mavarez and Sander Traa on <a href="https://unsplash.com">Unsplash</a>
      </p>
    </div>
  )
}
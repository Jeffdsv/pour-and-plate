import { useEffect, useState } from 'react'
import { Link, Navigate, NavLink, Route, Routes, useLocation, useNavigate } from 'react-router'
import { fetchMe, logout } from './auth'
import { fetchUsers } from './people'
import type { Person } from './people'
import type { User } from './types'
import LoginPage from './LoginPage'
import SignupPage from './SignupPage'
import MapPage from './MapPage'
import EveryonePage from './EveryonePage'
import SidePanel from './SidePanel'
import HomePage from './HomePage'
import ComingSoonPage from './ComingSoonPage'
import WineHubPage from './WineHubPage'
import WineGemsPage from './WineGemsPage'
import WinePairingPage from './WinePairingPage'
import StatsPage from './StatsPage'
import TogetherPage from './TogetherPage'
import { LoggedInContext } from './session'

// which map is shown: my own, everyone combined, or one friend by their id, and together if u want to visit same place.
type View = 'me' | 'everyone' | 'together' | number

// the main parts of the app, shown in the top bar, my profile only when logged in
const SECTIONS = [
  { to: '/', name: 'Home' },
  { to: '/map', name: 'Places' },
  { to: '/wine', name: 'Wine' },
  { to: '/beer', name: 'Beer' },
]
const PROFILE = { to: '/stats', name: 'My profile' }

// below this width we count it as a phone
const PHONE_WIDTH = 768

// shows the app to everyone, a visitor can look around and logs in to save things
function App() {
  // undefined while checking, null when nobody is logged in, a user when logged in
  const [user, setUser] = useState<User | null | undefined>(undefined)

  // everyone with an account and their counts, for the side panel
  const [people, setPeople] = useState<Person[]>([])

  // the map that is shown right now
  const [view, setView] = useState<View>('me')

  // the panel starts open on a computer and hidden on a phone
  const [panelOpen, setPanelOpen] = useState(() => window.innerWidth > PHONE_WIDTH)

  // the current address, so the top bar knows if we are on the map
  const location = useLocation()
  const navigate = useNavigate()
  const onMap = location.pathname === '/map'
  // the wine pages are dark red, so the corners around the top bar are dark red too
  const onWine = location.pathname.startsWith('/wine')
  // on a phone the section links fold into a small menu
  const [navOpen, setNavOpen] = useState(false)

  // on page load, ask my api if this browser is already logged in through its session cookie
  useEffect(() => {
    fetchMe()
      .then(setUser)
      .catch(() => setUser(null))
  }, [])

  // if any api call says 401, my session is gone, so the app goes back to visitor mode
  useEffect(() => {
    const handleExpired = () => {
      setView('me')
      setUser(null)
    }
    window.addEventListener('session-expired', handleExpired)

    // cleanup: stop listening if App is ever removed
    return () => window.removeEventListener('session-expired', handleExpired)
  }, [])

  // load the list of people once someone has logged in
  useEffect(() => {
    if (user) {
      fetchUsers()
        .then(setPeople)
        .catch((error) => console.error('could not load users', error))
    }
  }, [user])

  const handleLogout = () => {
    logout().finally(() => {
      setView('me')
      setUser(null)
      setPeople([])
      // back to the start page, so nothing private stays on the screen
      navigate('/')
    })
  }

  // after logging in, go back to the start page
  const handleLoggedIn = (loggedIn: User) => {
    setUser(loggedIn)
    navigate('/')
  }

  // on a phone the panel covers the map, so close it after picking someone
  const handleSelect = (next: View) => {
    setView(next)
    if (window.innerWidth <= PHONE_WIDTH) {
      setPanelOpen(false)
    }
  }

  // an invite link looks like /invite/abc123, then show the sign up page instead of everything else
  if (window.location.pathname.startsWith('/invite/')) {
    return <SignupPage token={window.location.pathname.substring('/invite/'.length)} />
  }

  // still checking, show nothing for a moment
  if (user === undefined) {
    return null
  }

  return (
    <div className={`app${onWine ? ' app-wine' : ''}`}>
      <header className="top-bar">
        {/* the side panel only exists on the map page */}
        {onMap && user && (
          <button className="menu-button" onClick={() => setPanelOpen(!panelOpen)} aria-label="Show maps">
            ☰
          </button>
        )}
        {/* the logo always takes you back to the start page */}
        <Link to="/" className="logo">
          Pour &amp; Plate
        </Link>

        {/* the main sections, the one you are on is underlined */}
        <nav className={`top-nav${navOpen ? ' open' : ''}`} aria-label="Sections">
          {(user ? [...SECTIONS, PROFILE] : SECTIONS).map((section) => (
            // end makes home only underlined on the start page, not on every page
            <NavLink key={section.to} to={section.to} end={section.to === '/'} onClick={() => setNavOpen(false)}>
              {section.name}
            </NavLink>
          ))}
        </nav>

        {user && <span className="user-name">{user.displayName}</span>}
        <button className="nav-toggle" onClick={() => setNavOpen(!navOpen)} aria-expanded={navOpen}>
          Menu
        </button>
        {/* a visitor sees log in, a logged in user sees log out */}
        {user ? (
          <button onClick={handleLogout}>Log out</button>
        ) : (
          <Link to="/login" className="login-link">
            Log in
          </Link>
        )}
      </header>

      {/* every page can ask if someone is logged in */}
      <LoggedInContext.Provider value={user !== null}>
        <Routes>
          <Route path="/" element={<HomePage loggedIn={user !== null} />} />
          <Route
            path="/login"
            element={user ? <Navigate to="/" replace /> : <LoginPage onLoggedIn={handleLoggedIn} />}
          />

          <Route
            path="/map"
            element={
              <div className="main">
                {/* the panel with my map and friends maps is only for logged in users */}
                {user && (
                  <SidePanel
                    me={user}
                    people={people}
                    view={view}
                    open={panelOpen}
                    onSelect={handleSelect}
                    onClose={() => setPanelOpen(false)}
                  />
                )}

                {/* everyone and go together get their own pages, my map and friends maps share MapPage */}
                {/* the key has the user in it, so logging out starts a fresh map without my saved pins */}
                {view === 'everyone' ? (
                  <EveryonePage />
                ) : view === 'together' ? (
                  <TogetherPage />
                ) : (
                  <MapPage
                    key={`${user?.id ?? 'visitor'}-${String(view)}`}
                    viewUserId={view === 'me' ? null : view}
                    visitor={user === null}
                  />
                )}
              </div>
            }
          />

          <Route path="/wine" element={<WineHubPage />} />
          <Route path="/wine/gems" element={<WineGemsPage />} />
          <Route path="/wine/pairing" element={<WinePairingPage />} />

          <Route
            path="/beer"
            element={<ComingSoonPage icon="🍺" title="Beer" text="Tips, beer styles and my own brewing notes." />}
          />

          {/* my profile needs an account, a visitor is sent to log in */}
          <Route path="/stats" element={user ? <StatsPage /> : <Navigate to="/login" replace />} />

          {/* any other address goes back to the start page */}
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </LoggedInContext.Provider>
    </div>
  )
}

export default App
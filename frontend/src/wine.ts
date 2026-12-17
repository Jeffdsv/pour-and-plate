import { apiFetch, csrfHeaders } from './api'

// the bottles in the rack, the same list as WineColour in java
export type WineColour = 'RED' | 'WHITE' | 'ROSE' | 'SPARKLING' | 'ORANGE'

// the currencies a user can pick, the same list as CurrencyCode in java
export type Currency = 'SEK' | 'EUR' | 'USD' | 'NOK' | 'DKK' | 'GBP'

// in the order they are shown in the dropdown
export const CURRENCIES: Currency[] = ['SEK', 'EUR', 'USD', 'NOK', 'DKK', 'GBP']

// a producer worth looking for, prices are already in my currency and null when unknown
export interface GemProducer {
  name: string
  note: string | null
  priceMin: number | null
  priceMax: number | null
  source: 'CURATED' | 'AI'
}

// one wine label, the same fields as GemRegion in java
export interface GemRegion {
  id: number
  country: string
  region: string
  colours: WineColour[]
  grapes: string
  style: string | null
  lookFor: string | null
  why: string
  tag: string
  imageUrl: string | null
  imageCredit: string | null
  source: 'CURATED' | 'AI'
  producers: GemProducer[]
}

export interface GemsResponse {
  currency: Currency
  gems: GemRegion[]
}

// the filters for the gems page, all of them optional
export interface GemFilters {
  colour?: WineColour
  country?: string
  maxPrice?: number
}

// gets the wine gems, only the filters that are set are sent
export async function fetchGems(filters: GemFilters): Promise<GemsResponse> {
  const params = new URLSearchParams()
  if (filters.colour) params.set('colour', filters.colour)
  if (filters.country) params.set('country', filters.country)
  if (filters.maxPrice) params.set('maxPrice', String(filters.maxPrice))

  const response = await apiFetch(`/api/wine/gems?${params}`)
  if (!response.ok) {
    throw new Error(`gems api answered ${response.status}`)
  }
  return response.json()
}

// saves which currency i want prices in
export async function updateCurrency(currency: Currency): Promise<void> {
  const response = await apiFetch('/api/users/me/currency', {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json', ...csrfHeaders() },
    body: JSON.stringify({ currency }),
  })
  if (!response.ok) {
    throw new Error(`currency api answered ${response.status}`)
  }
}

// a price range like 165 to 275 kr, or one price, or price not available
export function formatPrice(producer: GemProducer, currency: Currency): string {
  if (producer.priceMin === null) {
    return 'Price not available'
  }
  const format = new Intl.NumberFormat('sv-SE', { style: 'currency', currency, maximumFractionDigits: 0 })
  if (producer.priceMax === null || producer.priceMax === producer.priceMin) {
    return format.format(producer.priceMin)
  }
  return `${format.format(producer.priceMin)} – ${format.format(producer.priceMax)}`
}


// one message in the guide conversation, the same as GuideTurn in java
export interface GuideTurn {
  role: 'user' | 'guide'
  text: string
}

// the guide reply and its labels, prices already in my currency
export interface GuideResponse {
  reply: string
  currency: Currency
  gems: GemRegion[]
}

// asks the ai guide, a failed answer becomes an error with a message the page can show
// mode and market are the hidden gems or classics and sweden or anywhere choice, left out means gems anywhere
export async function askGuide(
  message: string,
  history: GuideTurn[],
  mode?: BottleMode,
  market?: BottleMarket,
): Promise<GuideResponse> {
  const response = await apiFetch('/api/wine/guide', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', ...csrfHeaders() },
    body: JSON.stringify({ message, history, mode, market }),
  })
  if (response.status === 429) {
    throw new Error('You have used all of your 40 questions today. Try again tomorrow.')
  }
  if (response.status === 503) {
    throw new Error('The guide is resting right now. Try again in a while.')
  }
  if (!response.ok) {
    throw new Error('Something went wrong. Try again.')
  }
  return response.json()
}
// one kind the user can click, like beef under meat
export interface PairingKind {
  id: number
  name: string
  hint: string | null
}

// one dish on the pairing page with its five kinds
export interface PairingDish {
  id: number
  name: string
  kinds: PairingKind[]
}

// one wine for a dish, rank 1 is the best match, region is the gem label or null
// sourceUrl and site show where an ai suggestion came from, both null for our own wines
export interface PairingWine {
  rank: number
  style: string
  colour: WineColour
  why: string
  source: 'CURATED' | 'AI'
  region: GemRegion | null
  sourceUrl: string | null
  site: string | null
}

// our curated mix of colours, or three whites, or three reds
export type WinePreference = 'SUGGESTED' | 'WHITE' | 'RED'

// the wines for one kind or one typed dish, dish is null for a typed dish
export interface PairingWines {
  kindId: number | null
  dish: string | null
  kind: string
  preference: WinePreference
  currency: Currency
  wines: PairingWine[]
}

// the text above each wine card, by rank
export const MATCH_LABELS: Record<number, string> = {
  1: 'Best match',
  2: 'Also works',
  3: 'Could work',
}

// the eight dishes with their kinds
export async function fetchDishes(): Promise<PairingDish[]> {
  const response = await apiFetch('/api/wine/pairing/dishes')
  if (!response.ok) {
    throw new Error(`pairing api answered ${response.status}`)
  }
  return response.json()
}

// the three wines for one kind
export async function fetchPairing(kindId: number): Promise<PairingWines> {
  const response = await apiFetch(`/api/wine/pairing?kind=${kindId}`)
  if (!response.ok) {
    throw new Error(`pairing api answered ${response.status}`)
  }
  return response.json()
}

// asks the ai sommelier about a typed dish, a failed answer becomes a message the page can show
export async function askPairing(dish: string): Promise<PairingWines> {
  const response = await apiFetch('/api/wine/pairing/ask', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', ...csrfHeaders() },
    body: JSON.stringify({ dish }),
  })
  if (response.status === 429) {
    throw new Error('You have used all of your 40 questions today. Try again tomorrow.')
  }
  if (response.status === 503) {
    throw new Error('The sommelier is resting right now. Try again in a while.')
  }
  if (!response.ok) {
    throw new Error('Something went wrong. Try again.')
  }
  return response.json()
}

// hidden gems or classics, the same as BottleMode in java
export type BottleMode = 'GEMS' | 'CLASSICS'

// where the bottles can be bought, the same as BottleMarket in java
export type BottleMarket = 'SE' | 'ANY'

// one real bottle, price already in my currency and null when unknown, site is like decanter.com
export interface PairingBottle {
  rank: number
  producer: string
  wine: string
  country: string | null
  region: string | null
  price: number | null
  why: string
  sourceUrl: string
  site: string
  source: 'CURATED' | 'AI'
}

// searched is false when nothing is saved yet and no search was asked for
export interface PairingBottles {
  mode: BottleMode
  market: BottleMarket
  currency: Currency
  searched: boolean
  bottles: PairingBottle[]
}

// three whites or three reds for a kind, saved ones come back for free
// search true lets the ai look in wine articles, which uses one of the daily questions
export async function fetchPreference(kind: number, preference: WinePreference, search: boolean): Promise<PairingWines> {
  const response = await apiFetch('/api/wine/pairing/colour', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', ...csrfHeaders() },
    body: JSON.stringify({ kind, preference, search }),
  })
  if (response.status === 429) {
    throw new Error('You have used all of your 40 questions today. Try again tomorrow.')
  }
  if (response.status === 503) {
    throw new Error('The sommelier is resting right now. Try again in a while.')
  }
  if (!response.ok) {
    throw new Error('Something went wrong. Try again.')
  }
  return response.json()
}

// three real bottles for one of the suggested wines, saved ones come back for free
// search true lets the ai look in wine reviews, which uses one of the daily questions
export async function fetchBottles(
  kind: number,
  preference: WinePreference,
  rank: number,
  mode: BottleMode,
  market: BottleMarket,
  search: boolean,
): Promise<PairingBottles> {
  const response = await apiFetch('/api/wine/pairing/bottles', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', ...csrfHeaders() },
    body: JSON.stringify({ kind, preference, rank, mode, market, search }),
  })
  if (response.status === 429) {
    throw new Error('You have used all of your 40 questions today. Try again tomorrow.')
  }
  if (response.status === 503) {
    throw new Error('The sommelier is resting right now. Try again in a while.')
  }
  if (!response.ok) {
    throw new Error('Something went wrong. Try again.')
  }
  return response.json()
}

// one amount like 220 kr, or price not available
export function formatAmount(amount: number | null, currency: Currency): string {
  if (amount === null) {
    return 'Price not available'
  }
  return new Intl.NumberFormat('sv-SE', { style: 'currency', currency, maximumFractionDigits: 0 }).format(amount)
}
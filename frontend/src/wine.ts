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
export async function askGuide(message: string, history: GuideTurn[]): Promise<GuideResponse> {
  const response = await apiFetch('/api/wine/guide', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', ...csrfHeaders() },
    body: JSON.stringify({ message, history }),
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
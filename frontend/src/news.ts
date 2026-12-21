// one headline for the start page, the same fields as NewsItem in java
export interface NewsItem {
  title: string
  url: string
  source: string
  date: string
}

// the newest headlines from the food and wine news feeds, open to everyone
export async function fetchNews(limit = 8): Promise<NewsItem[]> {
  const response = await fetch(`/api/news?limit=${limit}`)
  if (!response.ok) {
    throw new Error(`news answered ${response.status}`)
  }
  return response.json()
}

// each news site has its own colour from the app, so you see at once what kind of news it is
const SOURCE_COLOURS: Record<string, string> = {
  'Restaurangvärlden': 'var(--places)',
  'Besöksliv': 'var(--beer)',
  'Decanter': 'var(--wine)',
}

export function sourceColour(source: string): string {
  return SOURCE_COLOURS[source] ?? 'var(--stats)'
}
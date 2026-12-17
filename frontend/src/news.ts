// one news story for the start page, image is null when the feed has none
export interface NewsItem {
  title: string
  excerpt: string
  source: string
  date: string
  tag: 'Food' | 'Wine' | 'Beer'
  url: string
  image: string | null
}

// example stories so the page can be built before the real news feed exists
// they are replaced by headlines from rss feeds in the next step
export const SAMPLE_NEWS: NewsItem[] = [
  {
    title: 'New Michelin stars in Stockholm',
    excerpt: 'Three restaurants in the capital get their first star this year.',
    source: 'Example',
    date: '2026-12-15',
    tag: 'Food',
    url: '#',
    image: '/wine/pouring.jpg',
  },
  {
    title: 'Burgundy 2025, the first report',
    excerpt: 'A small but bright vintage after a warm summer.',
    source: 'Example',
    date: '2026-12-14',
    tag: 'Wine',
    url: '#',
    image: '/wine/vineyard.jpg',
  },
  {
    title: 'Winter beers at Systembolaget',
    excerpt: 'Twenty Christmas beers tasted side by side.',
    source: 'Example',
    date: '2026-12-12',
    tag: 'Beer',
    url: '#',
    image: null,
  },
  {
    title: 'Best value Champagne for New Year',
    excerpt: 'Ten bottles that taste like more than they cost.',
    source: 'Example',
    date: '2026-12-11',
    tag: 'Wine',
    url: '#',
    image: null,
  },
  {
    title: 'A new bistro opens on Södermalm',
    excerpt: 'From the team behind one of the city favourites.',
    source: 'Example',
    date: '2026-12-10',
    tag: 'Food',
    url: '#',
    image: null,
  },
]
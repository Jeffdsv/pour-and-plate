import { expect, test, type Page } from '@playwright/test'

// the logged in user, prices are shown in kronor
const SVENT = { id: 1, username: 'svent', displayName: 'Jeff', role: 'ADMIN', currency: 'SEK' }

// a wine label as the gems api sends it, with one producer at the given price in kronor
function gem(id: number, region: string, price: number, source: 'CURATED' | 'AI' = 'CURATED') {
  return {
    id,
    country: 'Testland',
    region,
    colours: ['RED'],
    grapes: 'Syrah',
    style: 'Fresh and fruity',
    lookFor: null,
    why: `Why ${region} is worth trying`,
    tag: 'Hidden region',
    imageUrl: null,
    imageCredit: null,
    source,
    producers: [{ name: `${region} Estate`, note: null, priceMin: price, priceMax: price + 50, source }],
  }
}

// four red gems, more than the three picks so the see all button shows up
const RED_GEMS = [gem(1, 'Valley One', 180), gem(2, 'Valley Two', 200), gem(3, 'Valley Three', 220), gem(4, 'Valley Four', 260)]

// every test starts logged in, on the gems page
async function openGemsPage(page: Page) {
  await page.route('**/api/auth/me', (route) => route.fulfill({ json: SVENT }))
  await page.route('**/api/users', (route) => route.fulfill({ json: [] }))
  await page.route('**/api/wine/gems**', (route) => route.fulfill({ json: { currency: 'SEK', gems: RED_GEMS } }))
  await page.goto('/wine/gems')
}

// clicking the red bottle shows three picks, and see all shows every gem
test('picking a bottle shows the top three and see all shows the rest', async ({ page }) => {
  await openGemsPage(page)

  await page.getByRole('button', { name: 'Red' }).click()

  await expect(page.getByRole('heading', { name: /Top red picks/ })).toBeVisible()
  await expect(page.locator('.wine-label')).toHaveCount(3)

  await page.getByRole('button', { name: 'See all 4 red gems' }).click()

  await expect(page.locator('.wine-label')).toHaveCount(4)
})

// a suggestion chip asks the guide, the reply and its label show up
test('the guide answers a suggestion with a reply and a label', async ({ page }) => {
  await openGemsPage(page)
  await page.route('**/api/wine/guide', (route) =>
    route.fulfill({
      json: { reply: 'Try a Kakheti red, savoury and unusual.', currency: 'SEK', gems: [gem(9, 'Kakheti', 190, 'AI')] },
    }),
  )

  await page.getByRole('button', { name: 'Red' }).click()
  await page.getByRole('button', { name: 'Something light for fish' }).click()

  await expect(page.locator('.wine-bubble.user')).toHaveText('Something light for fish')
  await expect(page.getByText('Try a Kakheti red, savoury and unusual.')).toBeVisible()
  await expect(page.getByRole('heading', { name: 'Kakheti' })).toBeVisible()
  await expect(page.locator('.wine-guide .wine-ai-tag')).toBeVisible()
})

// when the daily limit is reached the guide says so instead of failing quietly
test('the guide shows a message when the daily limit is reached', async ({ page }) => {
  await openGemsPage(page)
  await page.route('**/api/wine/guide', (route) => route.fulfill({ status: 429 }))

  await page.getByRole('button', { name: 'Red' }).click()
  await page.getByRole('button', { name: 'Surprise me with a hidden gem' }).click()

  await expect(page.getByText('You have used all of your 40 questions today')).toBeVisible()
})
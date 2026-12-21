import { expect, test } from '@playwright/test'

// the user the fake api logs in, the same shape as UserResponse in java
const SVENT = { id: 1, username: 'svent', displayName: 'Jeff', role: 'ADMIN', currency: 'SEK' }

// nobody is logged in, a visitor still sees the start page and a way to log in
test('shows the start page and a log in link to a visitor', async ({ page }) => {
  await page.route('**/api/auth/me', (route) => route.fulfill({ status: 401 }))

  await page.goto('/')

  await expect(page.getByRole('navigation', { name: 'Parts of the app' })).toBeVisible()
  await expect(page.getByRole('link', { name: 'Log in' })).toBeVisible()
})

// a wrong password shows the message from the api
test('shows an error for a wrong password', async ({ page }) => {
  await page.route('**/api/auth/me', (route) => route.fulfill({ status: 401 }))
  await page.route('**/api/auth/login', (route) =>
    route.fulfill({ status: 401, json: { detail: 'Wrong username or password' } }),
  )

  await page.goto('/login')
  await page.getByLabel('Username').fill('svent')
  await page.getByLabel('Password').fill('wrong')
  await page.getByRole('button', { name: 'Log in' }).click()

  await expect(page.getByText('Wrong username or password')).toBeVisible()
})

// the right password opens the start page
test('logs in and opens the start page', async ({ page }) => {
  await page.route('**/api/auth/me', (route) => route.fulfill({ status: 401 }))
  await page.route('**/api/auth/login', (route) => route.fulfill({ json: SVENT }))
  await page.route('**/api/users', (route) => route.fulfill({ json: [] }))

  await page.goto('/login')
  await page.getByLabel('Username').fill('svent')
  await page.getByLabel('Password').fill('secret')
  await page.getByRole('button', { name: 'Log in' }).click()

  // after logging in the start page shows its doors and the top bar has log out
  await expect(page.getByRole('navigation', { name: 'Parts of the app' })).toBeVisible()
  await expect(page.getByRole('button', { name: 'Log out' })).toBeVisible()
})
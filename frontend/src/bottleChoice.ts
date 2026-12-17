import type { BottleMarket, BottleMode } from './wine'

// what the user is looking for when buying bottles, remembered in this browser
export interface BottleChoice {
  mode: BottleMode
  market: BottleMarket
}

const CHOICE_KEY = 'pairing-bottle-choice'

// the remembered choice, storage can be turned off so a failure just gives the default
export function rememberedChoice(): BottleChoice {
  try {
    const saved = JSON.parse(localStorage.getItem(CHOICE_KEY) ?? 'null') as BottleChoice | null
    if (saved && ['GEMS', 'CLASSICS'].includes(saved.mode) && ['SE', 'ANY'].includes(saved.market)) {
      return saved
    }
  } catch {
    // a broken or blocked storage is the same as no choice
  }
  return { mode: 'GEMS', market: 'SE' }
}

export function rememberChoice(choice: BottleChoice) {
  try {
    localStorage.setItem(CHOICE_KEY, JSON.stringify(choice))
  } catch {
    // nothing to do, the choice still works until the page reloads
  }
}
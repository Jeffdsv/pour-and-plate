// short explanations for wine words in the suggested styles, like off dry or oaked
// the longest words come first, so unoaked is found before oaked
const WINE_WORDS: [string, string][] = [
  ['skin-contact white', 'Skin-contact white, or orange wine, is white wine made like a red, with more texture and a little grip.'],
  ['blanc de blancs', 'Blanc de Blancs is sparkling wine made only from white grapes, usually Chardonnay, so it is crisp and elegant.'],
  ['lightly oaked', 'Lightly oaked means a short time in oak barrels, a hint of vanilla without being heavy.'],
  ['sparkling red', 'Sparkling red is red wine with bubbles, like Lambrusco. Serve it cool.'],
  ['medium-sweet', 'Medium-sweet is clearly sweet but still fresh, lovely with spicy food.'],
  ['warm climate', 'Warm climate wines are riper and fuller, with soft fruit and a bit more alcohol.'],
  ['cool climate', 'Cool climate wines are fresher and lighter, with more acidity and less alcohol.'],
  ['full-bodied', 'Full-bodied means a big wine that fills your mouth, it needs rich food.'],
  ['amontillado', 'Amontillado is a fino sherry aged for longer, darker and nuttier but still dry.'],
  ['aged style', 'Aged style means it was kept for years before release, so it tastes nutty and complex.'],
  ['manzanilla', 'Manzanilla is a fino sherry from the seaside town of Sanlúcar, even lighter and saltier.'],
  ['spätlese', 'Spätlese is German for late picked, so the grapes are riper and the wine is often a little sweet.'],
  ['off-dry', 'Off-dry means just a touch of sweetness, which softens chili heat and salt.'],
  ['unoaked', 'Unoaked means made in steel tanks instead of oak, so it tastes fresh, crisp and fruity.'],
  ['malmsey', 'Malmsey is the sweetest style of Madeira, rich with caramel and orange peel.'],
  ['chilled', 'Chilled means serve it a little cold, about 30 minutes in the fridge.'],
  ['vintage', 'Vintage means the wine is from one single year, usually one of the best years.'],
  ['oaked', 'Oaked means aged in oak barrels, which gives a rounder, creamy taste with vanilla and toast.'],
  ['sweet', 'Sweet wines are dessert wines, they love blue cheese and desserts.'],
  ['fino', 'Fino is the palest and driest sherry, salty and nutty. Serve it cold.'],
  ['tart', 'Tart means sharp and fresh, like biting into a green apple.'],
]

// the explanations for the words found in these styles, each word only once
export function explainWineWords(styles: string[]): string[] {
  let text = styles.join(' | ').toLowerCase()
  const tips: string[] = []
  for (const [word, tip] of WINE_WORDS) {
    if (text.includes(word)) {
      tips.push(tip)
      // removed so a shorter word inside it, like oaked in unoaked, is not explained again
      text = text.split(word).join(' ')
    }
  }
  return tips
}
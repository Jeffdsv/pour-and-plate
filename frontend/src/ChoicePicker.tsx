import type { ReactElement } from 'react'
import type { BottleChoice } from './bottleChoice'
import type { BottleMarket, BottleMode } from './wine'
import './choicePicker.css'

// thin gold line icons, drawn in the colour of the text around them
const GemIcon = () => (
  <svg viewBox="0 0 24 24" aria-hidden="true">
    <path d="M6 4 H18 L22 9 L12 21 L2 9 Z" />
    <path d="M2 9 H22 M9 4 L7 9 L12 21 L17 9 L15 4" />
  </svg>
)

const MedalIcon = () => (
  <svg viewBox="0 0 24 24" aria-hidden="true">
    <circle cx="12" cy="9" r="6" />
    <circle cx="12" cy="9" r="3.5" />
    <path d="M8 14 L6 22 L9 20 L11 22 L12 15 M16 14 L18 22 L15 20 L13 22 L12 15" />
  </svg>
)

const FlagIcon = () => (
  <svg viewBox="0 0 24 24" aria-hidden="true">
    <rect x="2" y="5" width="20" height="14" rx="1" />
    <path d="M2 12 H22 M9 5 V19" />
  </svg>
)

const CompassIcon = () => (
  <svg viewBox="0 0 24 24" aria-hidden="true">
    <circle cx="12" cy="12" r="9" />
    <path d="M12 5 L14 12 L12 19 L10 12 Z" />
    <path d="M5 12 L12 10 L19 12 L12 14 Z" />
  </svg>
)

interface Option<T> {
  value: T
  name: string
  hint?: string
  icon: () => ReactElement
}

const MODES: Option<BottleMode>[] = [
  { value: 'GEMS', name: 'Hidden gems', hint: 'Small estates, great value', icon: GemIcon },
  { value: 'CLASSICS', name: 'Classics', hint: 'Fair prices for great rated wines', icon: MedalIcon },
]

const MARKETS: Option<BottleMarket>[] = [
  { value: 'SE', name: 'In Sweden', icon: FlagIcon },
  { value: 'ANY', name: 'Anywhere', icon: CompassIcon },
]

// one row of two choices, the picked one is gold
function Choices<T extends string>({ options, value, onPick }: { options: Option<T>[]; value: T; onPick: (v: T) => void }) {
  return (
    <div className="choice-options">
      {options.map((option) => (
        <button
          type="button"
          key={option.value}
          className={`choice-option${value === option.value ? ' on' : ''}`}
          onClick={() => onPick(option.value)}
        >
          <option.icon />
          <span>
            <span className="choice-option-name">{option.name}</span>
            {option.hint && <span className="choice-option-hint">{option.hint}</span>}
          </span>
        </button>
      ))}
    </div>
  )
}

// hidden gems or classics and where to buy, as gold line icons
// compact is the small one row version for the filter bar on the gems page
export default function ChoicePicker({
  choice,
  onChoice,
  compact = false,
}: {
  choice: BottleChoice
  onChoice: (choice: BottleChoice) => void
  compact?: boolean
}) {
  return (
    <div className={`choice-picker${compact ? ' compact' : ''}`}>
      <Choices
        options={compact ? MODES.map((m) => ({ ...m, hint: undefined })) : MODES}
        value={choice.mode}
        onPick={(mode) => onChoice({ ...choice, mode })}
      />
      <Choices options={MARKETS} value={choice.market} onPick={(market) => onChoice({ ...choice, market })} />
    </div>
  )
}
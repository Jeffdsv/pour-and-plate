import type { ReactElement } from 'react'

// the colour gradients for the drawings, drawn once on the page so every drawing can use them
export function DishArtDefs() {
  return (
    <svg width="0" height="0" style={{ position: 'absolute' }} aria-hidden="true">
      <defs>
        <radialGradient id="pp-meat" cx="45%" cy="40%" r="70%"><stop offset="0" stopColor="#9b4a2c"/><stop offset="1" stopColor="#4a170d"/></radialGradient>
        <linearGradient id="pp-fat" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stopColor="#f5e6cc"/><stop offset="1" stopColor="#cfae84"/></linearGradient>
        <radialGradient id="pp-skin" cx="40%" cy="35%" r="75%"><stop offset="0" stopColor="#f2b65a"/><stop offset="0.6" stopColor="#c8752a"/><stop offset="1" stopColor="#7e3d12"/></radialGradient>
        <linearGradient id="pp-fish" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stopColor="#5f7884"/><stop offset="0.55" stopColor="#b9c7cd"/><stop offset="1" stopColor="#eef2f3"/></linearGradient>
        <linearGradient id="pp-shrimp" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stopColor="#ffb08a"/><stop offset="1" stopColor="#d4462a"/></linearGradient>
        <radialGradient id="pp-broth" cx="50%" cy="45%" r="60%"><stop offset="0" stopColor="#f0c477"/><stop offset="1" stopColor="#b06a28"/></radialGradient>
        <linearGradient id="pp-bowl" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stopColor="#3b3b44"/><stop offset="1" stopColor="#111116"/></linearGradient>
        <radialGradient id="pp-yolk" cx="45%" cy="40%" r="60%"><stop offset="0" stopColor="#ffd75a"/><stop offset="1" stopColor="#e8861a"/></radialGradient>
        <radialGradient id="pp-sauce" cx="45%" cy="40%" r="65%"><stop offset="0" stopColor="#e2542f"/><stop offset="1" stopColor="#8c1d10"/></radialGradient>
        <linearGradient id="pp-pasta" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stopColor="#fbe7a6"/><stop offset="1" stopColor="#dba84a"/></linearGradient>
        <linearGradient id="pp-chz" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stopColor="#ffe08a"/><stop offset="1" stopColor="#e8a63a"/></linearGradient>
        <radialGradient id="pp-tomato" cx="38%" cy="35%" r="70%"><stop offset="0" stopColor="#ff7a55"/><stop offset="1" stopColor="#a81d14"/></radialGradient>
        <linearGradient id="pp-leaf" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stopColor="#82c05a"/><stop offset="1" stopColor="#2c6427"/></linearGradient>
        <radialGradient id="pp-grape" cx="35%" cy="30%" r="70%"><stop offset="0" stopColor="#b07ac0"/><stop offset="1" stopColor="#47175a"/></radialGradient>
        <radialGradient id="pp-lemon" cx="50%" cy="50%" r="50%"><stop offset="0" stopColor="#fff6b8"/><stop offset="1" stopColor="#f3d23a"/></radialGradient>
      </defs>
    </svg>
  )
}

// one big drawing per dish, the names are the same as in food_dish
const DISH_ART: Record<string, ReactElement> = {
  Meat: (
    <>
      <ellipse cx="60" cy="88" rx="42" ry="5" fill="#000" opacity="0.28" />
      <path d="M16 54 C14 32 40 18 64 20 C92 22 108 36 103 56 C99 74 78 82 56 80 C32 79 18 70 16 54Z" fill="url(#pp-fat)" />
      <path d="M19 54 C18 33 43 22 64 24 C89 26 104 38 99 56 C96 73 76 79 56 78 C34 77 20 68 19 54Z" fill="url(#pp-meat)" />
      <g stroke="#250904" strokeWidth="4" strokeLinecap="round" opacity="0.75">
      <path d="M34 42 L48 66" /><path d="M48 35 L64 68" /><path d="M64 33 L80 64" /><path d="M79 37 L90 56" /></g>
      <path d="M38 36 C48 30 62 29 72 32" stroke="#fff" strokeWidth="3" strokeLinecap="round" fill="none" opacity="0.15" />
      <path d="M66 16 Q84 6 104 12" stroke="#4f6b38" strokeWidth="2" fill="none" />
      <g fill="#5f8a3e"><ellipse cx="74" cy="10" rx="5" ry="1.6" transform="rotate(-40 74 10)" /><ellipse cx="80" cy="13" rx="5" ry="1.6" transform="rotate(30 80 13)" /><ellipse cx="86" cy="7" rx="5" ry="1.6" transform="rotate(-35 86 7)" /><ellipse cx="92" cy="12" rx="5" ry="1.6" transform="rotate(35 92 12)" /><ellipse cx="98" cy="8" rx="5" ry="1.6" transform="rotate(-30 98 8)" /></g>
    </>
  ),
  Poultry: (
    <>
      <ellipse cx="60" cy="88" rx="42" ry="5" fill="#000" opacity="0.28" />
      <path d="M22 58 C20 36 44 26 66 28 C88 30 100 44 96 62 C92 78 70 84 50 82 C32 80 23 72 22 58Z" fill="url(#pp-skin)" />
      <path d="M36 46 C44 36 60 33 72 36" stroke="#ffe0a0" strokeWidth="4" strokeLinecap="round" fill="none" opacity="0.45" />
      <path d="M30 62 C26 72 34 80 44 78" stroke="#7e3d12" strokeWidth="2" fill="none" opacity="0.5" />
      <ellipse cx="84" cy="70" rx="17" ry="10" transform="rotate(-28 84 70)" fill="url(#pp-skin)" stroke="#7e3d12" strokeWidth="1" />
      <path d="M96 62 L106 55" stroke="#f3e7cf" strokeWidth="5" strokeLinecap="round" />
      <circle cx="108" cy="52" r="3.2" fill="#f3e7cf" /><circle cx="109" cy="57" r="3.2" fill="#f3e7cf" />
      <ellipse cx="28" cy="68" rx="14" ry="8" transform="rotate(25 28 68)" fill="url(#pp-skin)" stroke="#7e3d12" strokeWidth="1" />
      <path d="M18 62 L10 56" stroke="#f3e7cf" strokeWidth="5" strokeLinecap="round" />
      <circle cx="8" cy="53" r="3" fill="#f3e7cf" /><circle cx="7" cy="58" r="3" fill="#f3e7cf" />
      <g fill="#3b2410" opacity="0.6"><circle cx="50" cy="44" r="1" /><circle cx="60" cy="50" r="1" /><circle cx="70" cy="44" r="1" /><circle cx="56" cy="60" r="1" /><circle cx="76" cy="56" r="1" /><circle cx="44" cy="56" r="1" /></g>
    </>
  ),
  Fish: (
    <>
      <ellipse cx="60" cy="88" rx="42" ry="5" fill="#000" opacity="0.28" />
      <path d="M50 38 C56 22 72 20 80 36Z" fill="#5f7884" />
      <path d="M12 54 C28 32 68 28 90 50 L110 34 C106 46 106 60 110 74 L90 58 C68 80 28 76 12 54Z" fill="url(#pp-fish)" stroke="#4d626c" strokeWidth="1" />
      <path d="M30 46 C30 54 30 60 34 66" stroke="#4d626c" strokeWidth="1.5" fill="none" />
      <circle cx="22" cy="50" r="3.2" fill="#fff" /><circle cx="22" cy="50" r="1.8" fill="#14181a" />
      <g stroke="#ffffff" strokeWidth="1" fill="none" opacity="0.45"><path d="M44 46 q4 4 0 8" /><path d="M54 44 q4 5 0 10" /><path d="M64 44 q4 5 0 10" /><path d="M74 46 q4 4 0 8" /></g>
      <path d="M56 64 C60 72 68 72 72 64Z" fill="#7d939d" />
      <circle cx="92" cy="80" r="11" fill="#f3d23a" /><circle cx="92" cy="80" r="9" fill="url(#pp-lemon)" />
      <g stroke="#f3d23a" strokeWidth="1"><path d="M92 71 L92 89" /><path d="M83 80 L101 80" /><path d="M86 74 L98 86" /><path d="M98 74 L86 86" /></g>
    </>
  ),
  Seafood: (
    <>
      <ellipse cx="60" cy="88" rx="42" ry="5" fill="#000" opacity="0.28" />
      <ellipse cx="26" cy="80" rx="20" ry="10" transform="rotate(-12 26 80)" fill="#1f2433" />
      <ellipse cx="26" cy="79" rx="16" ry="7" transform="rotate(-12 26 79)" fill="#f2a24a" />
      <path d="M12 82 C22 76 36 74 44 76" stroke="#2c3346" strokeWidth="1.5" fill="none" />
      <path d="M46 30 C72 16 100 36 90 62 C84 78 64 80 58 66" stroke="url(#pp-shrimp)" strokeWidth="16" strokeLinecap="round" fill="none" />
      <g stroke="#c2401f" strokeWidth="1.6" fill="none" opacity="0.8"><path d="M58 18 C60 26 60 32 56 38" /><path d="M70 18 C70 26 68 32 64 38" /><path d="M82 26 C78 32 76 38 70 42" /><path d="M92 40 C86 44 82 48 76 50" /><path d="M96 56 C88 56 84 58 78 58" /><path d="M90 70 C84 66 80 64 74 64" /></g>
      <path d="M58 66 L46 60 L48 72 Z" fill="#e0522e" /><path d="M58 66 L50 76 L60 76 Z" fill="#c8401f" />
      <path d="M44 30 C30 20 22 16 10 18" stroke="#d4462a" strokeWidth="1.2" fill="none" /><path d="M44 32 C32 28 24 30 14 34" stroke="#d4462a" strokeWidth="1.2" fill="none" />
      <circle cx="46" cy="34" r="2" fill="#2a0e08" />
    </>
  ),
  Vegetarian: (
    <>
      <ellipse cx="60" cy="88" rx="42" ry="5" fill="#000" opacity="0.28" />
      <g strokeLinecap="round"><path d="M20 84 L60 22" stroke="#5c9a3a" strokeWidth="6" /><path d="M30 86 L76 26" stroke="#4f8a32" strokeWidth="6" /><path d="M14 80 L46 24" stroke="#6aa845" strokeWidth="6" /></g>
      <g fill="#3f7a2a"><path d="M60 22 l-3 -8 l6 2 z" /><path d="M76 26 l-2 -8 l6 3 z" /><path d="M46 24 l-4 -7 l6 1 z" /></g>
      <circle cx="76" cy="62" r="24" fill="url(#pp-tomato)" />
      <path d="M66 48 C70 44 76 44 80 46" stroke="#fff" strokeWidth="3" strokeLinecap="round" fill="none" opacity="0.35" />
      <path d="M76 40 l-7 -5 l8 2 l2 -7 l2 7 l8 -2 l-7 5 l5 5 l-8 -2 l-3 6 l-1 -7 l-7 2 z" fill="#3f7a2a" />
      <circle cx="42" cy="76" r="10" fill="url(#pp-tomato)" />
      <path d="M90 82 C98 70 112 70 114 74 C110 84 98 88 90 82Z" fill="url(#pp-leaf)" />
      <path d="M90 82 C100 78 106 76 114 74" stroke="#2c6427" strokeWidth="1" fill="none" />
    </>
  ),
  Asian: (
    <>
      <ellipse cx="60" cy="88" rx="42" ry="5" fill="#000" opacity="0.28" />
      <path d="M80 14 L112 40" stroke="#c49a6c" strokeWidth="3.5" strokeLinecap="round" /><path d="M72 18 L108 46" stroke="#b08458" strokeWidth="3.5" strokeLinecap="round" />
      <path d="M12 46 C14 80 106 80 108 46Z" fill="url(#pp-bowl)" />
      <ellipse cx="60" cy="46" rx="48" ry="14" fill="#2a2a31" />
      <ellipse cx="60" cy="46" rx="44" ry="11.5" fill="url(#pp-broth)" />
      <g stroke="#fbe6a8" strokeWidth="1.6" fill="none" opacity="0.9"><path d="M24 48 q6 -5 12 0 t12 0 t12 0" /><path d="M30 52 q6 -5 12 0 t12 0 t12 0" /><path d="M40 44 q6 -4 12 0 t12 0" /></g>
      <rect x="74" y="28" width="16" height="20" rx="1" fill="#1d3322" transform="rotate(12 82 38)" />
      <ellipse cx="86" cy="48" rx="9" ry="6" fill="#fff8ee" /><ellipse cx="86" cy="48" rx="4.5" ry="3.2" fill="url(#pp-yolk)" />
      <g fill="#5fb04a"><circle cx="46" cy="42" r="1.8" /><circle cx="52" cy="46" r="1.8" /><circle cx="40" cy="47" r="1.8" /><circle cx="64" cy="50" r="1.8" /></g>
      <path d="M22 54 C40 60 80 60 98 54" stroke="#c0392b" strokeWidth="2" fill="none" opacity="0.55" />
    </>
  ),
  Pasta: (
    <>
      <ellipse cx="60" cy="88" rx="42" ry="5" fill="#000" opacity="0.28" />
      <g fill="none" stroke="url(#pp-pasta)" strokeWidth="3.2">
      <ellipse cx="60" cy="60" rx="40" ry="20" /><ellipse cx="58" cy="57" rx="34" ry="17" /><ellipse cx="62" cy="58" rx="28" ry="14" /><ellipse cx="60" cy="55" rx="22" ry="11" />
      <path d="M24 64 C40 50 80 48 96 62" /><path d="M28 54 C44 66 78 66 94 54" /><path d="M36 50 C52 40 74 42 88 52" /></g>
      <g fill="none" stroke="#c99a3e" strokeWidth="0.8" opacity="0.6"><ellipse cx="60" cy="60" rx="40" ry="20" /><ellipse cx="60" cy="55" rx="22" ry="11" /></g>
      <path d="M40 50 C40 38 54 34 64 36 C78 38 82 48 76 54 C70 60 48 60 40 50Z" fill="url(#pp-sauce)" />
      <circle cx="52" cy="44" r="3" fill="#ff8a66" opacity="0.6" />
      <path d="M62 36 C66 26 78 24 82 28 C80 36 70 40 62 36Z" fill="url(#pp-leaf)" />
      <g fill="#fff6dc"><rect x="48" y="50" width="3" height="2" /><rect x="58" y="46" width="3" height="2" /><rect x="66" y="52" width="3" height="2" /><rect x="54" y="54" width="2" height="2" /></g>
    </>
  ),
  Cheese: (
    <>
      <ellipse cx="60" cy="88" rx="42" ry="5" fill="#000" opacity="0.28" />
      <path d="M14 58 L96 38 L96 70 L14 72Z" fill="url(#pp-chz)" />
      <path d="M14 58 L80 28 L96 38Z" fill="#ffe9a6" />
      <path d="M80 28 L96 38 L96 70 L80 60Z" fill="#d98e2a" />
      <g fill="#d99a2e"><ellipse cx="40" cy="62" rx="5" ry="3.5" /><ellipse cx="62" cy="52" rx="6" ry="4.5" /><ellipse cx="78" cy="62" rx="4" ry="3" /><ellipse cx="54" cy="66" rx="3" ry="2" /></g>
      <g fill="#f6c45c"><ellipse cx="40" cy="61" rx="3.5" ry="2" /><ellipse cx="62" cy="51" rx="4.5" ry="3" /></g>
      <path d="M98 50 C102 44 108 44 110 46" stroke="#5b7a32" strokeWidth="1.6" fill="none" />
      <g><circle cx="102" cy="58" r="6" fill="url(#pp-grape)" /><circle cx="112" cy="60" r="6" fill="url(#pp-grape)" /><circle cx="106" cy="68" r="6" fill="url(#pp-grape)" /><circle cx="114" cy="72" r="5.5" fill="url(#pp-grape)" /><circle cx="104" cy="78" r="5.5" fill="url(#pp-grape)" /><circle cx="110" cy="84" r="5" fill="url(#pp-grape)" /></g>
    </>
  ),
}

// one small drawing per kind, the names are the same as in food_kind
const KIND_ART: Record<string, ReactElement> = {
  Beef: (
    <>
      <path d="M6 20 C6 10 18 6 26 8 C35 10 36 20 33 27 C30 34 18 35 12 32 C7 30 6 25 6 20Z" fill="url(#pp-fat)" />
      <path d="M9 20 C9 12 18 9 25 11 C32 13 33 20 30 26 C27 31 18 32 13 29 C10 27 9 24 9 20Z" fill="url(#pp-meat)" />
      <path d="M21 11 L21 30 M15 19 L21 19" stroke="#f3e7cf" strokeWidth="2" strokeLinecap="round" />
    </>
  ),
  Pork: (
    <>
      <rect x="6" y="14" width="28" height="14" rx="5" fill="url(#pp-meat)" />
      <g stroke="#f3e7cf" strokeWidth="2.5" strokeLinecap="round"><path d="M12 10 L12 31" /><path d="M20 10 L20 31" /><path d="M28 10 L28 31" /></g>
      <path d="M8 16 C14 14 26 14 32 16" stroke="#c46a3a" strokeWidth="2" fill="none" opacity="0.6" />
    </>
  ),
  Lamb: (
    <>
      <path d="M20 22 L35 8" stroke="#f3e7cf" strokeWidth="3.5" strokeLinecap="round" />
      <circle cx="14" cy="26" r="10" fill="url(#pp-fat)" /><circle cx="14" cy="26" r="7.5" fill="#b8504a" /><circle cx="13" cy="27" r="4" fill="#d9726a" />
    </>
  ),
  Game: (
    <>
      <g stroke="#c9a46e" strokeWidth="2.6" strokeLinecap="round" fill="none">
      <path d="M17 34 C14 24 10 18 6 8" /><path d="M12 20 L5 18" /><path d="M9 14 L12 6" />
      <path d="M23 34 C26 24 30 18 34 8" /><path d="M28 20 L35 18" /><path d="M31 14 L28 6" /></g>
      <ellipse cx="20" cy="34" rx="5" ry="3" fill="#7a4a26" />
    </>
  ),
  Cured: (
    <>
      <circle cx="15" cy="21" r="11" fill="#a8242c" stroke="#5e1016" strokeWidth="1.5" />
      <g fill="#fbe3e0"><circle cx="11" cy="17" r="1.6" /><circle cx="18" cy="15" r="1.2" /><circle cx="16" cy="23" r="1.8" /><circle cx="10" cy="25" r="1.2" /><circle cx="21" cy="21" r="1.4" /></g>
      <ellipse cx="29" cy="25" rx="7" ry="9" fill="#c03a40" stroke="#5e1016" strokeWidth="1.5" />
      <g fill="#fbe3e0"><circle cx="28" cy="22" r="1.2" /><circle cx="30" cy="28" r="1.4" /></g>
    </>
  ),
  Chicken: (
    <>
      <ellipse cx="17" cy="17" rx="11" ry="9" transform="rotate(-35 17 17)" fill="url(#pp-skin)" />
      <path d="M24 24 L32 32" stroke="#f3e7cf" strokeWidth="4" strokeLinecap="round" />
      <circle cx="34" cy="31" r="2.6" fill="#f3e7cf" /><circle cx="31" cy="34" r="2.6" fill="#f3e7cf" />
    </>
  ),
  Duck: (
    <>
      <path d="M6 26 C6 18 14 16 22 20 C26 14 34 14 34 22 C34 30 26 34 18 33 C10 33 6 30 6 26Z" fill="#7a5a3a" />
      <circle cx="13" cy="15" r="6" fill="#2f6a4a" /><path d="M7 15 L1 16 L7 18Z" fill="#f2a03a" /><circle cx="12" cy="14" r="1" fill="#111" />
      <path d="M18 24 C22 22 28 22 31 25" stroke="#c9a46e" strokeWidth="1.5" fill="none" />
    </>
  ),
  Turkey: (
    <>
      <ellipse cx="20" cy="22" rx="14" ry="10" fill="url(#pp-skin)" />
      <path d="M10 18 C14 13 24 12 30 16" stroke="#ffe0a0" strokeWidth="2" fill="none" opacity="0.5" strokeLinecap="round" />
      <path d="M8 28 L3 33" stroke="#f3e7cf" strokeWidth="3" strokeLinecap="round" /><path d="M32 28 L37 33" stroke="#f3e7cf" strokeWidth="3" strokeLinecap="round" />
    </>
  ),
  Goose: (
    <>
      <path d="M8 28 C8 22 14 20 22 22 C30 24 34 28 32 32 C28 35 14 35 10 33 C8 32 8 30 8 28Z" fill="#f4f1ea" />
      <path d="M14 23 C12 16 12 10 16 7" stroke="#f4f1ea" strokeWidth="4" strokeLinecap="round" fill="none" />
      <path d="M16 6 L22 8 L16 9Z" fill="#f08a2a" /><circle cx="16" cy="7" r="0.9" fill="#111" />
      <path d="M28 10 l-3 4 l4 0 z M32 10 l-2 4" fill="#2c6427" /><circle cx="30" cy="15" r="1.6" fill="#c8202a" />
    </>
  ),
  'Guinea fowl': (
    <>
      <ellipse cx="21" cy="24" rx="13" ry="10" fill="#4a4e5a" />
      <circle cx="11" cy="14" r="4.5" fill="#4a4e5a" /><circle cx="10" cy="12" r="2" fill="#e9e1d4" /><path d="M6 14 L2 15 L6 16Z" fill="#e2b24f" /><path d="M9 18 l-2 4 l3 -1 z" fill="#c8202a" />
      <g fill="#fff"><circle cx="16" cy="22" r="0.9" /><circle cx="20" cy="20" r="0.9" /><circle cx="24" cy="23" r="0.9" /><circle cx="28" cy="21" r="0.9" /><circle cx="18" cy="27" r="0.9" /><circle cx="23" cy="28" r="0.9" /><circle cx="28" cy="27" r="0.9" /></g>
    </>
  ),
  'White fish': (
    <>
      <path d="M4 24 C8 14 24 12 34 16 C38 20 36 28 30 30 C20 33 8 31 4 24Z" fill="#f6f2ea" stroke="#d8cfc0" strokeWidth="1" />
      <g stroke="#d8cfc0" strokeWidth="1" fill="none"><path d="M12 18 q3 5 0 10" /><path d="M19 16 q3 6 0 12" /><path d="M26 16 q3 6 0 12" /></g>
      <circle cx="32" cy="31" r="5" fill="url(#pp-lemon)" stroke="#f3d23a" />
    </>
  ),
  Salmon: (
    <>
      <path d="M4 22 C6 13 26 10 36 16 C38 22 34 30 26 31 C16 33 6 30 4 22Z" fill="#f0845a" />
      <g stroke="#ffd7c2" strokeWidth="1.6" fill="none" opacity="0.9"><path d="M10 15 q4 7 0 15" /><path d="M17 13 q4 8 0 18" /><path d="M24 13 q4 8 0 18" /><path d="M31 15 q3 7 0 14" /></g>
    </>
  ),
  Tuna: (
    <>
      <g><rect x="5" y="12" width="9" height="18" rx="1.5" fill="#8f2232" stroke="#6b5a52" strokeWidth="2" />
      <rect x="16" y="12" width="9" height="18" rx="1.5" fill="#a52a3a" stroke="#6b5a52" strokeWidth="2" />
      <rect x="27" y="12" width="9" height="18" rx="1.5" fill="#8f2232" stroke="#6b5a52" strokeWidth="2" /></g>
      <g fill="#f3e7cf"><circle cx="9" cy="12" r="0.8" /><circle cx="20" cy="12" r="0.8" /><circle cx="31" cy="12" r="0.8" /><circle cx="24" cy="12" r="0.8" /></g>
    </>
  ),
  Smoked: (
    <>
      <path d="M4 26 C10 18 26 16 32 24 L38 18 L37 26 L38 34 L32 28 C26 36 10 34 4 26Z" fill="#c8913a" />
      <g stroke="#5a3a16" strokeWidth="1.2" opacity="0.7"><path d="M12 21 L14 31" /><path d="M18 20 L20 31" /><path d="M24 20 L26 31" /></g>
      <circle cx="8" cy="25" r="1.2" fill="#2a1a0a" />
      <path d="M14 14 C11 11 16 9 13 5 M22 14 C19 11 24 9 21 5" stroke="#d9d4cc" strokeWidth="1.5" fill="none" strokeLinecap="round" opacity="0.8" />
    </>
  ),
  Fried: (
    <>
      <path d="M4 24 C4 16 16 14 24 17 C30 19 30 27 24 29 C16 32 4 31 4 24Z" fill="#e0a43a" />
      <g fill="#c97f1f"><circle cx="10" cy="22" r="1.2" /><circle cx="16" cy="25" r="1.4" /><circle cx="21" cy="21" r="1" /><circle cx="12" cy="27" r="1" /></g>
      <g stroke="#f7d36b" strokeWidth="3" strokeLinecap="round"><path d="M28 12 L30 32" /><path d="M32 10 L33 32" /><path d="M36 13 L35 32" /></g>
    </>
  ),
  Shrimp: (
    <>
      <path d="M14 10 C26 6 34 16 30 26 C27 33 18 33 16 28" stroke="url(#pp-shrimp)" strokeWidth="8" strokeLinecap="round" fill="none" />
      <g stroke="#c2401f" strokeWidth="1" fill="none"><path d="M20 6 C21 10 20 13 18 15" /><path d="M27 10 C25 13 23 15 21 16" /><path d="M32 20 C28 21 26 22 24 22" /></g>
      <path d="M16 28 L9 26 L11 33Z" fill="#e0522e" /><circle cx="14" cy="12" r="1.2" fill="#2a0e08" />
    </>
  ),
  Mussels: (
    <>
      <path d="M20 34 C10 30 6 16 12 8 C16 4 20 10 20 34Z" fill="#1f2433" />
      <path d="M20 34 C30 30 34 16 28 8 C24 4 20 10 20 34Z" fill="#2a3146" />
      <path d="M20 31 C26 27 29 18 26 12 C23 10 21 16 20 31Z" fill="#f2a24a" />
    </>
  ),
  Oysters: (
    <>
      <path d="M4 24 C4 12 20 6 30 10 C38 14 38 28 28 32 C18 36 4 34 4 24Z" fill="#8c8a80" />
      <path d="M8 23 C8 15 20 11 28 14 C34 17 33 27 26 29 C18 31 8 30 8 23Z" fill="#e9e6dc" />
      <path d="M13 22 C14 18 22 17 26 20 C28 23 24 26 19 26 C15 26 13 24 13 22Z" fill="#c9c3b3" />
    </>
  ),
  Lobster: (
    <>
      <path d="M10 34 C8 24 12 16 20 14" stroke="#c8301e" strokeWidth="5" strokeLinecap="round" fill="none" />
      <path d="M20 14 C16 6 24 2 30 6 C36 10 34 18 28 18 L24 14 Z" fill="#d93a24" />
      <path d="M20 14 C22 20 30 24 34 20 C30 22 26 18 24 14Z" fill="#b8281a" />
      <g fill="#ffb08a" opacity="0.6"><circle cx="27" cy="9" r="1.2" /><circle cx="31" cy="12" r="1" /></g>
    </>
  ),
  Scallops: (
    <>
      <path d="M20 34 L4 18 C6 8 34 8 36 18 Z" fill="#f2b07a" />
      <g stroke="#d9803f" strokeWidth="1.4"><path d="M20 34 L8 13" /><path d="M20 34 L14 10" /><path d="M20 34 L20 9" /><path d="M20 34 L26 10" /><path d="M20 34 L32 13" /></g>
      <path d="M15 34 L25 34 L22 30 L18 30Z" fill="#d9803f" />
    </>
  ),
  Mushrooms: (
    <>
      <path d="M5 20 C5 9 35 9 35 20Z" fill="#9a6a44" />
      <path d="M8 19 C10 14 16 12 20 12" stroke="#c99a74" strokeWidth="2" fill="none" strokeLinecap="round" />
      <path d="M15 20 L14 33 C16 35 24 35 26 33 L25 20Z" fill="#f1e6d4" />
    </>
  ),
  Roots: (
    <>
      <circle cx="18" cy="24" r="10" fill="#7a1f4a" /><path d="M18 34 L17 39" stroke="#7a1f4a" strokeWidth="2" strokeLinecap="round" />
      <path d="M14 20 C16 18 20 18 22 19" stroke="#c45a8a" strokeWidth="1.6" fill="none" strokeLinecap="round" />
      <path d="M18 14 C14 6 10 6 8 8 C10 12 14 14 18 14Z" fill="url(#pp-leaf)" /><path d="M19 14 C22 4 28 4 30 6 C28 12 24 14 19 14Z" fill="url(#pp-leaf)" />
      <path d="M30 30 L36 18" stroke="#e98a2a" strokeWidth="5" strokeLinecap="round" />
    </>
  ),
  Legumes: (
    <>
      <path d="M6 12 C16 6 32 10 36 20 C30 18 14 16 6 12Z" fill="url(#pp-leaf)" />
      <g fill="#8fc46a"><circle cx="16" cy="13" r="2.4" /><circle cx="22" cy="14" r="2.4" /><circle cx="28" cy="16" r="2.4" /></g>
      <g fill="#b5562e"><ellipse cx="12" cy="28" rx="3" ry="2" /><ellipse cx="18" cy="31" rx="3" ry="2" /><ellipse cx="24" cy="28" rx="3" ry="2" /><ellipse cx="30" cy="31" rx="3" ry="2" /><ellipse cx="15" cy="34" rx="3" ry="2" /><ellipse cx="22" cy="34" rx="3" ry="2" /><ellipse cx="27" cy="34" rx="2.6" ry="1.8" /></g>
    </>
  ),
  'Tomato dishes': (
    <>
      <circle cx="19" cy="21" r="14" fill="#2b2b30" /><path d="M32 18 L39 14" stroke="#2b2b30" strokeWidth="3" strokeLinecap="round" />
      <circle cx="19" cy="21" r="11.5" fill="url(#pp-sauce)" />
      <ellipse cx="14" cy="19" rx="4.5" ry="4" fill="#fff8ee" /><circle cx="14" cy="19" r="2" fill="url(#pp-yolk)" />
      <ellipse cx="23" cy="25" rx="4.5" ry="4" fill="#fff8ee" /><circle cx="23" cy="25" r="2" fill="url(#pp-yolk)" />
      <g fill="#5fb04a"><circle cx="21" cy="15" r="1" /><circle cx="12" cy="27" r="1" /></g>
    </>
  ),
  Greens: (
    <>
      <g strokeLinecap="round"><path d="M12 36 L18 8" stroke="#6aa845" strokeWidth="4" /><path d="M20 36 L22 6" stroke="#5c9a3a" strokeWidth="4" /><path d="M28 36 L26 8" stroke="#4f8a32" strokeWidth="4" /></g>
      <g fill="#3f7a2a"><path d="M18 8 l-2 -5 l4 2z" /><path d="M22 6 l-1 -5 l3 3z" /><path d="M26 8 l0 -5 l3 3z" /></g>
      <rect x="11" y="24" width="18" height="4" rx="1" fill="#d9a86a" />
    </>
  ),
  Thai: (
    <>
      <path d="M4 20 C6 34 34 34 36 20Z" fill="#e9e3d6" /><ellipse cx="20" cy="20" rx="16" ry="5" fill="#8fae4a" />
      <g fill="#f6f0d8"><circle cx="14" cy="19" r="1.6" /><circle cx="24" cy="21" r="1.6" /></g>
      <path d="M26 8 C32 10 34 14 32 18" stroke="#d22a1e" strokeWidth="3" strokeLinecap="round" fill="none" /><path d="M26 8 L24 5" stroke="#3f7a2a" strokeWidth="1.5" />
    </>
  ),
  Indian: (
    <>
      <path d="M4 20 C6 34 34 34 36 20Z" fill="#b8733a" /><path d="M3 20 L37 20" stroke="#d99a5a" strokeWidth="2" />
      <ellipse cx="20" cy="20" rx="15" ry="4.5" fill="#e07a2a" />
      <g fill="#4f8a32"><circle cx="15" cy="19" r="1.4" /><circle cx="22" cy="20" r="1.4" /><circle cx="26" cy="18" r="1.2" /></g>
      <path d="M24 12 C30 6 38 10 36 16 C32 14 28 14 24 12Z" fill="#f0d29a" />
    </>
  ),
  Japanese: (
    <>
      <rect x="6" y="20" width="28" height="11" rx="5" fill="#f6f2ea" />
      <path d="M5 20 C10 12 30 12 35 20 C30 23 10 23 5 20Z" fill="#f0845a" />
      <g stroke="#ffd7c2" strokeWidth="1.2" opacity="0.9"><path d="M12 15 L14 21" /><path d="M19 14 L21 21" /><path d="M26 15 L28 21" /></g>
      <rect x="17" y="17" width="5" height="15" fill="#1d3322" />
    </>
  ),
  Chinese: (
    <>
      <ellipse cx="20" cy="28" rx="17" ry="6" fill="#b88a52" /><rect x="3" y="22" width="34" height="6" fill="#c99a62" />
      <ellipse cx="20" cy="22" rx="17" ry="6" fill="#d9b07a" />
      <g fill="#f6f2ea"><path d="M9 22 C9 15 17 15 17 22Z" /><path d="M17 21 C17 13 25 13 25 21Z" /><path d="M24 22 C24 15 32 15 32 22Z" /></g>
      <g stroke="#d8cfc0" strokeWidth="0.8" fill="none"><path d="M13 16 L13 21" /><path d="M21 14 L21 20" /><path d="M28 16 L28 21" /></g>
    </>
  ),
  Korean: (
    <>
      <circle cx="20" cy="21" r="15" fill="#2b2b30" /><circle cx="20" cy="21" r="12" fill="#3d3d44" />
      <g stroke="#5a5a62" strokeWidth="1.2"><path d="M8 17 L32 17" /><path d="M8 21 L32 21" /><path d="M8 25 L32 25" /></g>
      <g fill="url(#pp-meat)"><rect x="10" y="14" width="9" height="5" rx="2" transform="rotate(-12 14 16)" /><rect x="21" y="19" width="10" height="5" rx="2" transform="rotate(10 26 21)" /><rect x="12" y="23" width="9" height="5" rx="2" transform="rotate(-6 16 25)" /></g>
    </>
  ),
  Tomato: (
    <>
      <g fill="none" stroke="url(#pp-pasta)" strokeWidth="2"><ellipse cx="20" cy="24" rx="15" ry="8" /><ellipse cx="20" cy="23" rx="11" ry="6" /><path d="M7 26 C14 20 26 20 33 25" /></g>
      <path d="M12 20 C12 14 20 12 24 13 C30 15 30 20 26 22 C22 24 14 24 12 20Z" fill="url(#pp-sauce)" />
      <path d="M22 12 C24 7 30 7 31 9 C30 12 26 13 22 12Z" fill="url(#pp-leaf)" />
    </>
  ),
  Cream: (
    <>
      <g fill="none" stroke="url(#pp-pasta)" strokeWidth="2"><ellipse cx="20" cy="24" rx="15" ry="8" /><ellipse cx="20" cy="23" rx="11" ry="6" /><path d="M7 26 C14 20 26 20 33 25" /></g>
      <path d="M11 21 C11 15 20 13 25 14 C31 16 31 21 27 23 C22 25 13 25 11 21Z" fill="#f8efd6" />
      <circle cx="20" cy="19" r="3.4" fill="url(#pp-yolk)" />
      <g fill="#3a2a20"><circle cx="14" cy="21" r="0.8" /><circle cx="26" cy="20" r="0.8" /><circle cx="23" cy="23" r="0.8" /><circle cx="16" cy="17" r="0.7" /></g>
    </>
  ),
  Pesto: (
    <>
      <g fill="none" stroke="url(#pp-pasta)" strokeWidth="2"><ellipse cx="20" cy="24" rx="15" ry="8" /><ellipse cx="20" cy="23" rx="11" ry="6" /><path d="M7 26 C14 20 26 20 33 25" /></g>
      <path d="M11 21 C11 15 20 13 25 14 C31 16 31 21 27 23 C22 25 13 25 11 21Z" fill="#5f9a3a" />
      <path d="M20 12 C22 5 30 5 32 8 C30 12 25 13 20 12Z" fill="url(#pp-leaf)" />
      <g fill="#f3e7cf"><circle cx="16" cy="19" r="1" /><circle cx="22" cy="21" r="1" /><circle cx="25" cy="17" r="0.9" /></g>
    </>
  ),
  Pizza: (
    <>
      <path d="M20 36 L5 8 C14 4 26 4 35 8 Z" fill="#f3c25a" />
      <path d="M5 8 C14 4 26 4 35 8 L33 12 C25 8 15 8 7 12Z" fill="#c8832e" />
      <path d="M20 32 L8 12 C15 9 25 9 32 12Z" fill="#d9442a" />
      <g fill="#fbf3e0"><circle cx="17" cy="16" r="2.6" /><circle cx="24" cy="18" r="2.4" /><circle cx="20" cy="24" r="2" /></g>
      <path d="M14 21 C16 19 18 20 18 21 C16 22 15 22 14 21Z" fill="#2c6427" />
    </>
  ),
  Baked: (
    <>
      <rect x="5" y="12" width="30" height="20" rx="2" fill="#f3d48a" />
      <rect x="5" y="16" width="30" height="3" fill="#b8301e" /><rect x="5" y="22" width="30" height="3" fill="#b8301e" /><rect x="5" y="28" width="30" height="2.5" fill="#f8efd6" />
      <path d="M5 12 C10 9 30 9 35 12 L35 14 L5 14Z" fill="#d98a2e" />
      <g fill="#a85a1a"><circle cx="12" cy="11" r="1.2" /><circle cx="22" cy="10.5" r="1.2" /><circle cx="29" cy="11" r="1.2" /></g>
    </>
  ),
  Soft: (
    <>
      <path d="M4 26 L30 12 L36 18 L36 28 L4 32Z" fill="#fbf6ea" />
      <path d="M7 26 L30 14 L33 19 L33 27 L7 30Z" fill="#f6dd9a" />
      <path d="M33 22 C30 25 31 28 28 30 L33 30Z" fill="#f6dd9a" />
    </>
  ),
  Hard: (
    <>
      <path d="M4 26 L28 12 L36 18 L36 30 L4 32Z" fill="url(#pp-chz)" />
      <path d="M28 12 L36 18 L36 30 L28 24Z" fill="#b9782a" />
      <path d="M4 26 L28 12 L36 18 L10 28Z" fill="#ffe9a6" />
      <g fill="#e8b24a"><circle cx="14" cy="29" r="1" /><circle cx="22" cy="27" r="1.2" /></g>
    </>
  ),
  Blue: (
    <>
      <path d="M4 26 L28 12 L36 18 L36 30 L4 32Z" fill="#efe8d6" />
      <path d="M28 12 L36 18 L36 30 L28 24Z" fill="#cfc4a8" />
      <g stroke="#3f5a7a" strokeWidth="1.5" fill="none" strokeLinecap="round"><path d="M10 28 q3 -3 6 0" /><path d="M18 26 q3 -4 6 -1" /><path d="M26 28 q2 -3 5 -1" /><path d="M14 23 q2 -2 4 0" /><path d="M22 21 q2 -2 4 0" /></g>
      <g fill="#2e4a6a"><circle cx="12" cy="30" r="0.9" /><circle cx="30" cy="25" r="0.9" /></g>
    </>
  ),
  Goat: (
    <>
      <rect x="4" y="14" width="26" height="14" rx="7" fill="#f7f5ef" />
      <ellipse cx="30" cy="21" rx="6" ry="7" fill="#fbfaf6" stroke="#d8d4c8" strokeWidth="1" />
      <ellipse cx="30" cy="21" rx="4" ry="5" fill="#f1ece0" />
      <g fill="#5a7a3a"><circle cx="10" cy="17" r="0.9" /><circle cx="15" cy="22" r="0.9" /><circle cx="20" cy="17" r="0.9" /><circle cx="24" cy="24" r="0.9" /></g>
    </>
  ),
  'Washed rind': (
    <>
      <ellipse cx="20" cy="28" rx="15" ry="6" fill="#a8763e" /><rect x="5" y="20" width="30" height="8" fill="#b9874e" />
      <ellipse cx="20" cy="20" rx="15" ry="6" fill="#d9883a" />
      <ellipse cx="20" cy="20" rx="11" ry="4" fill="#e89a4a" />
      <path d="M20 20 L31 18 L30 22 Z" fill="#f6dd9a" />
    </>
  ),
}

// a drawn dish by its name, a name without a drawing shows nothing
export default function DishArt({ name }: { name: string }) {
  const art = DISH_ART[name]
  if (!art) {
    return null
  }
  return (
    <svg className="pairing-art" viewBox="0 0 120 100" aria-hidden="true">
      {art}
    </svg>
  )
}

// a small drawn kind for the round buttons, a name without a drawing shows nothing
export function KindArt({ name }: { name: string }) {
  const art = KIND_ART[name]
  if (!art) {
    return null
  }
  return (
    <svg className="pairing-kind-art" viewBox="0 0 40 40" aria-hidden="true">
      {art}
    </svg>
  )
}
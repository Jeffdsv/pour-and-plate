import { createContext, useContext } from 'react'

// true when someone is logged in, so any page can hide what a visitor cannot use
export const LoggedInContext = createContext(false)

// a visitor without an account gets false
export function useLoggedIn(): boolean {
  return useContext(LoggedInContext)
}
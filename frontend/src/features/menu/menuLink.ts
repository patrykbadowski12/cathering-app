export const MENU_SECTION_ID = 'jadlospis'
export const DIET_SEARCH_PARAM = 'dieta'
export const KCAL_SEARCH_PARAM = 'kcal'

export function menuLinkFor(dietSlug: string, kcal?: number) {
  const params = new URLSearchParams({ [DIET_SEARCH_PARAM]: dietSlug })
  if (kcal !== undefined) {
    params.set(KCAL_SEARCH_PARAM, String(kcal))
  }
  return { pathname: '/', search: `?${params.toString()}`, hash: MENU_SECTION_ID }
}

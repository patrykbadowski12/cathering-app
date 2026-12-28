export const MENU_ADMIN_PATH = '/admin/jadlospis'

export function menuEditorPath(dietId: string): string {
  return `${MENU_ADMIN_PATH}/${dietId}`
}

export const SESSION_USER_ID_KEY = 'ngoma_session_user_id'

function readStoredUserId(): number | null {
  try {
    const raw = localStorage.getItem(SESSION_USER_ID_KEY)
    if (raw === null) return null
    const userId = Number(raw)
    if (Number.isSafeInteger(userId) && userId > 0) return userId
    localStorage.removeItem(SESSION_USER_ID_KEY)
  } catch {
    return null
  }
  return null
}

let currentUserId = readStoredUserId()

export function getCurrentUserId(): number | null {
  return currentUserId
}

export function setCurrentUserId(userId: number): void {
  if (!Number.isSafeInteger(userId) || userId <= 0) {
    throw new Error('Identifiant utilisateur invalide')
  }
  try {
    localStorage.setItem(SESSION_USER_ID_KEY, String(userId))
  } catch {
    throw new Error("Impossible d'enregistrer la session sur cet appareil")
  }
  currentUserId = userId
}

export function clearCurrentUserId(): boolean {
  let cleared = true
  try {
    localStorage.removeItem(SESSION_USER_ID_KEY)
  } catch (error) {
    console.error("Impossible de supprimer la session enregistrée", error)
    cleared = false
  } finally {
    currentUserId = null
  }
  return cleared
}

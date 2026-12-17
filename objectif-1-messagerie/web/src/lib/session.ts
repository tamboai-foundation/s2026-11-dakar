let currentUserId: number | null = null

export function getCurrentUserId(): number | null {
  return currentUserId
}

export function setCurrentUserId(userId: number): void {
  currentUserId = userId
}

export function clearCurrentUserId(): void {
  currentUserId = null
}

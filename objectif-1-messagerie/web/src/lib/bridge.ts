import { TModelerAccountBridge } from './tmAccountBridge'
import { TModelerMessagingBridge } from './tmMessagingBridge'
import { VideoBridgeTModeler } from './tmVideoBridge'
import { getCurrentUserId } from './session'
import type { AccountBridge, MessagingBridge, VideoBridge } from './types'

// Point de bascule mock -> TModeler : remplacer ces trois instances par des implémentations qui appellent le core Kotlin/Wasm.
export const accountBridge: AccountBridge = new TModelerAccountBridge()
export const messagingBridge: MessagingBridge = new TModelerMessagingBridge()
export const videoBridge: VideoBridge = new VideoBridgeTModeler(() => getCurrentUserId() ?? 0)

export * from './types'
export { ME } from './mock'

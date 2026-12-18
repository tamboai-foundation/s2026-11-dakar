import { VideoBridgeMock } from './mock'
import { TModelerAccountBridge } from './tmAccountBridge'
import { TModelerMessagingBridge } from './tmMessagingBridge'
import type { AccountBridge, MessagingBridge, VideoBridge } from './types'

// Point de bascule mock -> TModeler : remplacer ces trois instances par des implémentations qui appellent le core Kotlin/Wasm.
export const accountBridge: AccountBridge = new TModelerAccountBridge()
export const messagingBridge: MessagingBridge = new TModelerMessagingBridge()
export const videoBridge: VideoBridge = new VideoBridgeMock()

export * from './types'
export { ME } from './mock'

import { TModelerAccountBridge } from './tmAccountBridge'
import { TModelerMessagingBridge } from './tmMessagingBridge'
import { VideoBridgeTModeler } from './tmVideoBridge'
import type { AccountBridge, MessagingBridge, VideoBridge } from './types'

// Point de bascule mock -> TModeler
export const accountBridge: AccountBridge = new TModelerAccountBridge()
export const messagingBridge: MessagingBridge = new TModelerMessagingBridge()
export const videoBridge: VideoBridge = new VideoBridgeTModeler()

export * from './types'
export { ME } from './mock'

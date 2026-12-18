import { useEffect, useState } from 'react'
import { accountBridge, type User } from './lib/bridge'
import { startTModeler } from './lib/tm'
import Splash from './components/Splash'
import Auth from './components/Auth'
import Shell from './components/Shell'

type Phase = 'splash' | 'auth' | 'home'

export default function App() {
  const [phase, setPhase] = useState<Phase>('splash')
  const [user, setUser] = useState<User | null>(null)
  const [startupError, setStartupError] = useState('')

  useEffect(() => {
    let alive = true
    ;(async () => {
      try {
        await startTModeler()
        const u = await accountBridge.restoreSession()
        if (!alive) return
        setUser(u)
        setPhase(u ? 'home' : 'auth')
      } catch (error) {
        if (!alive) return
        setStartupError(error instanceof Error ? error.message : "Impossible de restaurer la session")
        setPhase('auth')
      }
    })()
    return () => {
      alive = false
    }
  }, [])

  if (phase === 'splash') return <Splash />
  if (phase === 'auth' || !user) {
    return (
      <Auth
        initialError={startupError}
        onDone={(u) => {
          setUser(u)
          setStartupError('')
          setPhase('home')
        }}
      />
    )
  }
  return (
    <Shell
      user={user}
      onLogout={async () => {
        try {
          await accountBridge.logout()
          setStartupError('')
        } catch (error) {
          setStartupError(error instanceof Error ? error.message : "La déconnexion n'a pas pu nettoyer la session enregistrée")
        } finally {
          setUser(null)
          setPhase('auth')
        }
      }}
    />
  )
}

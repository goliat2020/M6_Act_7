import { useEffect, useMemo, useState } from 'react'
import './App.css'

const API_BASE = 'http://localhost:8080'
const RECOVERY_ENDPOINT = `${API_BASE}/api/pokemon/estado-inicial`
const DEFAULT_BATTLE = { pokemon1Vida: 100, pokemon2Vida: 100 }

const toVidaValue = (value, fallback) => {
  const parsed = Number(value)
  return Number.isFinite(parsed) ? Math.max(0, Math.round(parsed)) : fallback
}

const normalizeBattleData = (data, fallback) => ({
  pokemon1Vida: toVidaValue(data?.pokemon1Vida, fallback.pokemon1Vida),
  pokemon2Vida: toVidaValue(data?.pokemon2Vida, fallback.pokemon2Vida),
})

function App() {
  const [battle, setBattle] = useState(DEFAULT_BATTLE)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [sync, setSync] = useState('Conectando...')

  const pokemones = useMemo(
    () => [
      { id: 'pokemon1', nombre: 'Pikachu', vida: battle.pokemon1Vida },
      { id: 'pokemon2', nombre: 'Charmander', vida: battle.pokemon2Vida },
    ],
    [battle],
  )

  useEffect(() => {
    let activo = true
    let pollingId = null

    const recuperarEstadoInicial = async ({ silent = false } = {}) => {
      try {
        const response = await fetch(RECOVERY_ENDPOINT)
        if (!response.ok) {
          throw new Error('No se pudo recuperar la vida inicial')
        }

        const data = await response.json()
        if (activo) {
          setBattle((prev) => normalizeBattleData(data, prev))
          if (!silent) {
            setError('')
          }
        }
      } catch (e) {
        if (activo && !silent) {
          setError(e.message)
        }
      } finally {
        if (activo) {
          setLoading(false)
        }
      }
    }

    const iniciarRecuperacionPeriodica = () => {
      if (pollingId !== null) {
        return
      }

      pollingId = window.setInterval(() => {
        recuperarEstadoInicial({ silent: true })
      }, 4000)
    }

    const detenerRecuperacionPeriodica = () => {
      if (pollingId === null) {
        return
      }
      window.clearInterval(pollingId)
      pollingId = null
    }

    recuperarEstadoInicial()

    const eventSource = new EventSource(`${API_BASE}/battle/stream`)

    eventSource.onopen = () => {
      if (activo) {
        detenerRecuperacionPeriodica()
        setSync('En tiempo real')
        recuperarEstadoInicial({ silent: true })
      }
    }

    eventSource.onmessage = (event) => {
      try {
        const data = JSON.parse(event.data)
        if (activo) {
          setBattle((prev) => normalizeBattleData(data, prev))
          setError('')
        }
      } catch {
        if (activo) {
          setError('Error leyendo actualizacion del servidor')
        }
      }
    }

    eventSource.onerror = () => {
      if (activo) {
        setSync('Reconectando...')
        recuperarEstadoInicial({ silent: true })
        iniciarRecuperacionPeriodica()
      }
    }

    return () => {
      activo = false
      detenerRecuperacionPeriodica()
      eventSource.close()
    }
  }, [])

  const atacar = async (atacante) => {
    try {
      setError('')

      const response = await fetch(`${API_BASE}/api/pokemon/ataque`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({ atacante, puntosAtaque: 20 }),
      })

      if (!response.ok) {
        throw new Error('No se pudo registrar el ataque')
      }

      const data = await response.json()
      setBattle((prev) => normalizeBattleData(data, prev))
    } catch (e) {
      setError(e.message)
    }
  }

  return (
    <main className="app">
      <h1>Batalla Pokemon</h1>
      <p className="subtitle">Sincronizacion Firestore + Listener SSE</p>

      <div className="status-row">
        <span className="badge">Estado: {sync}</span>
        {loading ? <span className="badge loading">Cargando vida inicial...</span> : null}
      </div>

      {error ? <p className="error">{error}</p> : null}

      <section className="arena">
        {pokemones.map((pokemon) => {
          const porcentaje = Math.max(0, Math.min(100, pokemon.vida))
          const isPokemon1 = pokemon.id === 'pokemon1'
          const atacante = isPokemon1 ? 'pokemon1' : 'pokemon2'
          const labelBoton = isPokemon1
            ? 'Atacar a Charmander (-20)'
            : 'Atacar a Pikachu (-20)'

          return (
            <article className="card" key={pokemon.id}>
              <h2>{pokemon.nombre}</h2>
              <p className="hp">Vida: {pokemon.vida}</p>
              <div className="bar">
                <div className="bar-fill" style={{ width: `${porcentaje}%` }}></div>
              </div>
              <button
                type="button"
                onClick={() => atacar(atacante)}
                disabled={loading || pokemon.vida <= 0}
              >
                {labelBoton}
              </button>
            </article>
          )
        })}
      </section>
    </main>
  )
}

export default App

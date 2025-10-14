import { useEffect, useState } from 'react'
import './App.css'
import placeholder from './assets/placeholder.svg'

const IconHome = () => (
  <svg className="icon" viewBox="0 0 24 24" xmlns="http://www.w3.org/2000/svg">
    <path d="M12 3l9 8h-3v9h-12v-9h-3l9-8z" fill="currentColor" />
  </svg>
)

const IconStore = () => (
  <svg className="icon" viewBox="0 0 24 24" xmlns="http://www.w3.org/2000/svg">
    <path d="M4 6h16l-1 4h-14l-1-4zm2 6h12v8h-12v-8z" fill="currentColor" />
  </svg>
)

const IconCart = () => (
  <svg className="icon" viewBox="0 0 24 24" xmlns="http://www.w3.org/2000/svg">
    <path d="M7 18c-1.1 0-1.99.9-1.99 2s.89 2 1.99 2c1.11 0 2-.9 2-2s-.89-2-2-2zm10 0c-1.1 0-1.99.9-1.99 2s.89 2 1.99 2c1.11 0 2-.9 2-2s-.89-2-2-2zm-12.31-16l.94 2h13.37l-2.21 7h-9.16l-1.1 3h11v2h-13c-.55 0-1-.45-1-1 0-.12.02-.24.06-.35l1.72-4.65-2.31-6h-1.56v-2h3.26z" fill="currentColor" />
  </svg>
)

const IconUser = () => (
  <svg className="icon" viewBox="0 0 24 24" xmlns="http://www.w3.org/2000/svg">
    <path d="M12 12c2.76 0 5-2.24 5-5s-2.24-5-5-5-5 2.24-5 5 2.24 5 5 5zm0 2c-4.33 0-8 2.17-8 5v3h16v-3c0-2.83-3.67-5-8-5z" fill="currentColor" />
  </svg>
)

const authBase = import.meta.env.VITE_XANO_AUTH_BASE as string
const storeBase = import.meta.env.VITE_XANO_STORE_BASE as string

type User = { id?: number; name?: string; nombre?: string; email?: string }
type Product = { id?: number; name?: string; nombre?: string; price?: number; precio?: number; image_url?: string }

function App() {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [token, setToken] = useState<string | null>(null)
  const [me, setMe] = useState<User | null>(null)
  const [products, setProducts] = useState<Product[]>([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const formatPrice = (value: number | undefined | null) => {
    if (value == null) return '—'
    try {
      return new Intl.NumberFormat('es-MX', { style: 'currency', currency: 'MXN' }).format(Number(value))
    } catch {
      return `${value}`
    }
  }

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault()
    setLoading(true)
    setError(null)
    try {
      const res = await fetch(`${authBase}auth/login`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email, password })
      })
      if (!res.ok) throw new Error(`Login falló: ${res.status}`)
      const data = await res.json()
      const t = data.token || data.authToken || data.access_token
      if (!t) throw new Error('La respuesta de login no contiene token')
      setToken(t)
    } catch (err) {
      setError((err as Error).message)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    const fetchMeAndProducts = async () => {
      if (!token) return
      try {
        setLoading(true)
        const meRes = await fetch(`${authBase}auth/me`, {
          headers: { Authorization: `Bearer ${token}` }
        })
        if (meRes.ok) {
          const meData = await meRes.json()
          setMe(meData)
        }
        const prodRes = await fetch(`${storeBase}producto`, {
          headers: { Authorization: `Bearer ${token}` }
        })
        if (prodRes.ok) {
          const prodData = await prodRes.json()
          setProducts(Array.isArray(prodData) ? prodData : [])
        }
      } catch (err) {
        setError((err as Error).message)
      } finally {
        setLoading(false)
      }
    }
    fetchMeAndProducts()
  }, [token])

  const logout = () => {
    setToken(null)
    setMe(null)
    setProducts([])
  }

  return (
    <div className="container">
      <h1>Xano Store (Web)</h1>

      {!token ? (
        <form onSubmit={handleLogin} className="card" style={{ maxWidth: 420 }}>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
            <label>
              Email
              <input
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                type="email"
                placeholder="usuario@example.com"
                required
              />
            </label>
            <label>
              Password
              <input
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                type="password"
                placeholder="••••••••"
                required
              />
            </label>
            <button type="submit" disabled={loading}>
              {loading ? 'Ingresando…' : 'Login'}
            </button>
            {error && <p style={{ color: 'red' }}>{error}</p>}
          </div>
        </form>
      ) : (
        <>
          <div className="card" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <div>
              <strong>Bienvenido:</strong> {me?.name || me?.nombre || me?.email}
            </div>
            <button onClick={logout}>Logout</button>
          </div>

          <h2>Productos</h2>
          <div className="product-grid">
            {products.map((p) => (
              <div className="card product-card" key={`${p.id}-${p.nombre || p.name}`}>
                <img
                  className="product-image"
                  src={p.image_url || placeholder}
                  alt={(p.nombre || p.name || `Producto #${p.id}`) as string}
                  onError={(e) => (e.currentTarget.src = placeholder)}
                />
                <div className="product-info">
                  <div className="product-title">{p.nombre || p.name || `Producto #${p.id}`}</div>
                  <div className="price">{formatPrice((p.precio as number) ?? (p.price as number))}</div>
                </div>
              </div>
            ))}
            {products.length === 0 && <p>No hay productos</p>}
          </div>
        </>
      )}

      <div style={{ marginTop: 24, opacity: 0.6, fontSize: 12 }}>
        Base auth: {authBase} | Base store: {storeBase}
      </div>

      {/* Barra inferior con logos */}
      <footer className="bottom-bar">
        <button className="icon-btn" title="Inicio">
          <IconHome />
          <span>Inicio</span>
        </button>
        <button className="icon-btn" title="Catálogo">
          <IconStore />
          <span>Catálogo</span>
        </button>
        <button className="icon-btn" title="Carrito">
          <IconCart />
          <span>Carrito</span>
        </button>
        <button className="icon-btn" title="Perfil">
          <IconUser />
          <span>Perfil</span>
        </button>
      </footer>
    </div>
  )
}

export default App

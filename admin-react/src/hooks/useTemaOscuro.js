import { useEffect, useState } from 'react'

// true cuando la app está en modo oscuro. Se actualiza en cuanto el usuario cambia el modo.
export function useTemaOscuro() {
  const [oscuro, setOscuro] = useState(() => document.documentElement.dataset.tema === 'oscuro')

  useEffect(() => {
    const observador = new MutationObserver(() => {
      setOscuro(document.documentElement.dataset.tema === 'oscuro')
    })
    observador.observe(document.documentElement, { attributes: true, attributeFilter: ['data-tema'] })
    return () => observador.disconnect()
  }, [])

  return oscuro
}

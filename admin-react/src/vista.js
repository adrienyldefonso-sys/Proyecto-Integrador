import { distanciaKm } from './zona'

// Punto con más parcelas a menos de radioKm: el lugar donde más se agrupan. Null si no hay puntos.
export function zonaMasDensa(puntos, radioKm = 15) {
  let mejor = null
  let mejorCuenta = -1
  puntos.forEach((punto) => {
    const cuenta = puntos.filter(
      (otro) => distanciaKm(punto.latitud, punto.longitud, otro.latitud, otro.longitud) <= radioKm,
    ).length
    if (cuenta > mejorCuenta) {
      mejor = punto
      mejorCuenta = cuenta
    }
  })
  return mejor
}

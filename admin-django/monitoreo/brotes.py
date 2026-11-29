"""Vigilancia de brotes: parcelas con tizón tardío cercanas entre sí en el mismo periodo."""
from .geo import distancia_km

PLAGA_TIZON = "Potato___Late_blight"
FOCO_ALTA = 4  # parcelas afectadas a partir de las cuales el foco es de nivel alto


def agrupar_focos(puntos, km, minimo):
    """Agrupa parcelas cercanas.

    `puntos` tiene una entrada por parcela, con id, latitud, longitud y fecha.
    Empieza por la parcela más reciente y reúne a las que estén a `km` o menos
    y todavía no pertenezcan a otro foco. Un grupo solo es foco si tiene al menos `minimo` parcelas.
    Devuelve los grupos, del más grande al más pequeño, y un diccionario parcela_id -> número de foco.
    """
    pendientes = sorted(puntos, key=lambda punto: punto["fecha"], reverse=True)
    libres = {punto["id"] for punto in pendientes}
    grupos = []
    for semilla in pendientes:
        if semilla["id"] not in libres:
            continue
        grupo = [
            punto
            for punto in pendientes
            if punto["id"] in libres
            and distancia_km(semilla["latitud"], semilla["longitud"], punto["latitud"], punto["longitud"]) <= km
        ]
        if len(grupo) < minimo:
            continue
        libres -= {punto["id"] for punto in grupo}
        grupos.append(grupo)
    grupos.sort(key=len, reverse=True)
    asignacion = {
        punto["id"]: numero
        for numero, grupo in enumerate(grupos, start=1)
        for punto in grupo
    }
    return grupos, asignacion


def construir_respuesta(puntos, km, minimo):
    """Resumen listo para el panel: focos, parcelas en el mapa y totales."""
    grupos, asignacion = agrupar_focos(puntos, km, minimo)
    focos = []
    for numero, grupo in enumerate(grupos, start=1):
        fechas = [punto["fecha"] for punto in grupo]
        focos.append({
            "id": numero,
            "nivel": "ALTA" if len(grupo) >= FOCO_ALTA else "MEDIA",
            "latitud": round(sum(punto["latitud"] for punto in grupo) / len(grupo), 5),
            "longitud": round(sum(punto["longitud"] for punto in grupo) / len(grupo), 5),
            "parcelas": len(grupo),
            "detecciones": sum(punto["detecciones"] for punto in grupo),
            "confirmadas": sum(punto["confirmadas"] for punto in grupo),
            "primera": min(fechas),
            "ultima": max(fechas),
            "lista": [
                {
                    "id": punto["id"],
                    "nombre": punto["nombre"],
                    "agricultor": punto["agricultor"],
                    "fecha": punto["fecha"],
                }
                for punto in sorted(grupo, key=lambda punto: punto["fecha"], reverse=True)
            ],
        })
    return {
        "focos": focos,
        "puntos": [
            {
                "id": punto["id"],
                "nombre": punto["nombre"],
                "latitud": punto["latitud"],
                "longitud": punto["longitud"],
                "foco": asignacion.get(punto["id"]),
                "fecha": punto["fecha"],
            }
            for punto in puntos
        ],
        "parcelas_afectadas": len(puntos),
        "detecciones": sum(punto["detecciones"] for punto in puntos),
    }

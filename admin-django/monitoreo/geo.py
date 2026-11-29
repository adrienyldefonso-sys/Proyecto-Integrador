"""Distancias sobre la superficie terrestre, para agrupar parcelas cercanas."""
from math import asin, cos, radians, sin, sqrt

RADIO_TIERRA_KM = 6371.0


def distancia_km(lat1, lon1, lat2, lon2):
    """Distancia en kilómetros entre dos puntos (fórmula del semiverseno)."""
    la1, lo1, la2, lo2 = map(radians, (lat1, lon1, lat2, lon2))
    a = sin((la2 - la1) / 2) ** 2 + cos(la1) * cos(la2) * sin((lo2 - lo1) / 2) ** 2
    return 2 * RADIO_TIERRA_KM * asin(sqrt(min(1.0, a)))

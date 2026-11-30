"""Funciones del administrador sobre el equipo y los agricultores: brotes, rendimiento y comunicados."""
from datetime import datetime, timedelta

from django.shortcuts import get_object_or_404
from django.utils import timezone
from rest_framework.exceptions import ValidationError
from rest_framework.response import Response
from rest_framework.views import APIView

from .brotes import PLAGA_TIZON, construir_respuesta
from .models import Comunicado, Diagnostico, Parcela, Usuario
from .permisos import EsAdministrador
from .seguridad import registrar_accion

HORAS_SIN_REVISAR = 48   # una revisión pendiente más antigua que esto cuenta como vencida
TOPE_COMUNICADOS = 50    # avisos que muestra el panel
E = Diagnostico.EstadoRevision


def _numero(texto, por_defecto, minimo, maximo, nombre, tipo=int):
    if texto in (None, ""):
        return por_defecto
    try:
        valor = tipo(texto)
    except (TypeError, ValueError):
        valor = None
    if valor is None or not minimo <= valor <= maximo:
        raise ValidationError({nombre: f"Usa un número entre {minimo} y {maximo}."})
    return valor


def _limpio(valor):
    """Convierte las fechas a texto ISO para que el JSON las acepte."""
    if isinstance(valor, datetime):
        return valor.isoformat()
    if isinstance(valor, dict):
        return {clave: _limpio(item) for clave, item in valor.items()}
    if isinstance(valor, list):
        return [_limpio(item) for item in valor]
    return valor


def _media(valores):
    return round(sum(valores) / len(valores), 1) if valores else None


class BrotesView(APIView):
    """Focos de tizón tardío: parcelas cercanas con detecciones en el mismo periodo."""
    permission_classes = [EsAdministrador]

    def get(self, request):
        dias = _numero(request.query_params.get("dias"), 14, 1, 90, "dias")
        km = _numero(request.query_params.get("km"), 1.0, 0.1, 10.0, "km", tipo=float)
        minimo = _numero(request.query_params.get("minimo"), 2, 2, 20, "minimo")
        desde = timezone.now() - timedelta(days=dias)

        detecciones = (
            Diagnostico.objects.filter(
                plaga_detectada=PLAGA_TIZON,
                fecha_captura__gte=desde,
                parcela__isnull=False,
                parcela__latitud__isnull=False,
                parcela__longitud__isnull=False,
            )
            .select_related("parcela", "parcela__usuario")
            .order_by("-fecha_captura")
        )
        # Una entrada por parcela: la fecha es la de su detección más reciente
        por_parcela = {}
        for diagnostico in detecciones:
            parcela = diagnostico.parcela
            entrada = por_parcela.get(parcela.id)
            if entrada is None:
                entrada = {
                    "id": parcela.id,
                    "nombre": parcela.nombre,
                    "agricultor": parcela.usuario.username,
                    "latitud": parcela.latitud,
                    "longitud": parcela.longitud,
                    "fecha": diagnostico.fecha_captura,
                    "detecciones": 0,
                    "confirmadas": 0,
                }
                por_parcela[parcela.id] = entrada
            entrada["detecciones"] += 1
            if diagnostico.estado_revision == E.CONFIRMADA:
                entrada["confirmadas"] += 1

        respuesta = construir_respuesta(list(por_parcela.values()), km, minimo)
        respuesta.update({"dias": dias, "km": km, "minimo": minimo})
        return Response(_limpio(respuesta))


class RendimientoView(APIView):
    """Trabajo del equipo de agrónomos en un periodo y estado actual de las revisiones."""
    permission_classes = [EsAdministrador]

    def get(self, request):
        dias = _numero(request.query_params.get("dias"), 30, 1, 365, "dias")
        ahora = timezone.now()
        desde = ahora - timedelta(days=dias)

        filas = {
            cuenta.pk: {
                "usuario": cuenta.username,
                "activo": cuenta.is_active,
                "revisadas": 0,
                "confirmadas": 0,
                "corregidas": 0,
                "horas": [],
            }
            for cuenta in Usuario.objects.filter(rol=Usuario.Rol.AGRONOMO).order_by("username")
        }
        revisiones = Diagnostico.objects.filter(
            estado_revision__in=[E.CONFIRMADA, E.CORREGIDA],
            fecha_revision__gte=desde,
            revisado_por__isnull=False,
        ).values_list("revisado_por_id", "estado_revision", "fecha_captura", "fecha_revision")

        confirmadas = corregidas = 0
        horas_totales = []
        for revisor_id, estado, captura, revision in revisiones:
            fila = filas.get(revisor_id)
            if fila is None:
                continue
            horas = max(0.0, (revision - captura).total_seconds() / 3600)
            fila["revisadas"] += 1
            fila["horas"].append(horas)
            horas_totales.append(horas)
            if estado == E.CONFIRMADA:
                fila["confirmadas"] += 1
                confirmadas += 1
            else:
                fila["corregidas"] += 1
                corregidas += 1

        pendientes = Diagnostico.objects.filter(estado_revision=E.SOLICITADA)
        total_pendientes = pendientes.count()
        vencidas = pendientes.filter(
            fecha_captura__lt=ahora - timedelta(hours=HORAS_SIN_REVISAR)
        ).count()
        return Response({
            "dias": dias,
            "agronomos": [
                {
                    "usuario": fila["usuario"],
                    "activo": fila["activo"],
                    "revisadas": fila["revisadas"],
                    "confirmadas": fila["confirmadas"],
                    "corregidas": fila["corregidas"],
                    "tiempo_medio_horas": _media(fila["horas"]),
                }
                for fila in filas.values()
            ],
            "estados": {
                "confirmadas": confirmadas,
                "corregidas": corregidas,
                "pendientes": total_pendientes,
            },
            "pendientes": total_pendientes,
            "vencidas": vencidas,
            "tiempo_medio_horas": _media(horas_totales),
        })


def _comunicado_json(comunicado):
    return {
        "id": comunicado.pk,
        "titulo": comunicado.titulo,
        "mensaje": comunicado.mensaje,
        "alcance": comunicado.alcance,
        "latitud": comunicado.latitud,
        "longitud": comunicado.longitud,
        "radio_km": comunicado.radio_km,
        "creado": comunicado.creado.isoformat(),
        "activo": comunicado.activo,
        "creado_por": comunicado.creado_por.username if comunicado.creado_por else None,
    }


class ComunicadosView(APIView):
    """Avisos que la app de los agricultores recibe como notificación."""
    permission_classes = [EsAdministrador]

    def get(self, request):
        comunicados = Comunicado.objects.select_related("creado_por")[:TOPE_COMUNICADOS]
        return Response([_comunicado_json(comunicado) for comunicado in comunicados])

    def post(self, request):
        datos = request.data
        titulo = str(datos.get("titulo", "")).strip()
        mensaje = str(datos.get("mensaje", "")).strip()
        alcance = str(datos.get("alcance", Comunicado.Alcance.TODOS)).strip().upper()

        errores = {}
        if not titulo or len(titulo) > 120:
            errores["titulo"] = "Escribe un título de hasta 120 caracteres."
        if not mensaje or len(mensaje) > 500:
            errores["mensaje"] = "Escribe un mensaje de hasta 500 caracteres."
        if alcance not in Comunicado.Alcance.values:
            errores["alcance"] = "Elige a todos los agricultores o a una zona."

        latitud = longitud = radio = None
        if alcance == Comunicado.Alcance.ZONA and "alcance" not in errores:
            try:
                latitud = float(datos.get("latitud"))
                longitud = float(datos.get("longitud"))
                radio = float(datos.get("radio_km"))
            except (TypeError, ValueError):
                errores["zona"] = "Indica la latitud, la longitud y el radio en kilómetros."
            else:
                if not (-90 <= latitud <= 90 and -180 <= longitud <= 180):
                    errores["zona"] = "Las coordenadas están fuera de rango."
                elif not 0.1 <= radio <= 50:
                    errores["radio_km"] = "El radio debe estar entre 0.1 y 50 km."
        if errores:
            raise ValidationError(errores)

        comunicado = Comunicado.objects.create(
            titulo=titulo,
            mensaje=mensaje,
            alcance=alcance,
            latitud=latitud,
            longitud=longitud,
            radio_km=radio,
            creado_por=request.user,
        )
        alcance_texto = "todos los agricultores" if alcance == Comunicado.Alcance.TODOS else f"zona de {radio} km"
        registrar_accion(request, "COMUNICADO_CREADO", "comunicado", comunicado.pk,
                         f"{titulo} ({alcance_texto})")
        return Response(_comunicado_json(comunicado), status=201)


class ComunicadoDesactivarView(APIView):
    permission_classes = [EsAdministrador]

    def post(self, request, comunicado_id):
        comunicado = get_object_or_404(Comunicado, pk=comunicado_id)
        comunicado.activo = False
        comunicado.save(update_fields=["activo"])
        registrar_accion(request, "COMUNICADO_DESACTIVADO", "comunicado", comunicado.pk, comunicado.titulo)
        return Response(_comunicado_json(comunicado))


class ComunicadoBorrarView(APIView):
    """Borra un aviso de forma definitiva. Primero hay que desactivarlo."""
    permission_classes = [EsAdministrador]

    def delete(self, request, comunicado_id):
        comunicado = get_object_or_404(Comunicado, pk=comunicado_id)
        if comunicado.activo:
            return Response({"detail": "Desactiva el aviso antes de borrarlo."}, status=400)
        pk, titulo = comunicado.pk, comunicado.titulo
        comunicado.delete()
        registrar_accion(request, "COMUNICADO_ELIMINADO", "comunicado", pk, titulo)
        return Response(status=204)


class ParcelasMapaView(APIView):
    """Parcelas con ubicación de todos los agricultores, para elegir la zona de un comunicado en el mapa."""
    permission_classes = [EsAdministrador]

    def get(self, request):
        parcelas = (
            Parcela.objects.select_related("usuario")
            .filter(latitud__isnull=False, longitud__isnull=False)
            .order_by("nombre")
        )
        datos = [
            {
                "id": parcela.id,
                "nombre": parcela.nombre,
                "cultivo": parcela.cultivo or "",
                "latitud": parcela.latitud,
                "longitud": parcela.longitud,
                "usuario_id": parcela.usuario_id,
                "agricultor": parcela.usuario.get_full_name() or parcela.usuario.username,
            }
            for parcela in parcelas
        ]
        return Response(datos)


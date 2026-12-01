"""Funciones del administrador: accesos al panel, auditoría y calidad de los datos."""
import csv
from datetime import datetime, time, timedelta

from django.db.models import Count, Q
from django.http import HttpResponse
from django.shortcuts import get_object_or_404
from django.utils import timezone
from django.utils.dateparse import parse_date
from rest_framework.exceptions import NotFound, ValidationError
from rest_framework.response import Response
from rest_framework.views import APIView

from .models import BloqueoAcceso, Diagnostico, EventoAuditoria, Parcela, SesionMovil, SolicitudAgronomo, Usuario
from .permisos import EsAdministrador
from .seguridad import desbloquear, normalizar_usuario, registrar_accion

LIMITE_AUDITORIA = 200   # eventos que muestra el panel
LIMITE_CSV = 5000        # eventos que exporta el CSV
HORAS_SIN_REVISAR = 48   # una revisión pendiente más antigua que esto cuenta como vencida

E = Diagnostico.EstadoRevision


def _fecha(texto, nombre, final=False):
    if not texto:
        return None
    try:
        fecha = parse_date(texto)
    except ValueError:
        fecha = None
    if fecha is None:
        raise ValidationError({nombre: "Usa el formato AAAA-MM-DD."})
    return timezone.make_aware(datetime.combine(fecha, time.max if final else time.min))


def _eventos_filtrados(params):
    eventos = EventoAuditoria.objects.all()
    accion = params.get("accion", "").strip()
    if accion:
        eventos = eventos.filter(accion=accion)
    desde = _fecha(params.get("desde", ""), "desde")
    hasta = _fecha(params.get("hasta", ""), "hasta", final=True)
    if desde:
        eventos = eventos.filter(fecha__gte=desde)
    if hasta:
        eventos = eventos.filter(fecha__lte=hasta)
    return eventos


def _nombres_de(eventos):
    ids = {evento.usuario_id for evento in eventos if evento.usuario_id}
    return dict(Usuario.objects.filter(pk__in=ids).values_list("pk", "username"))


def _seguro_para_csv(valor):
    """Evita que una celda se interprete como fórmula al abrir el CSV en Excel."""
    texto = "" if valor is None else str(valor)
    return "'" + texto if texto[:1] in ("=", "+", "-", "@") else texto


class ResumenAdminView(APIView):
    permission_classes = [EsAdministrador]

    def get(self, request):
        ahora = timezone.now()
        return Response({
            "bloqueos_activos": BloqueoAcceso.objects.filter(bloqueado_hasta__gt=ahora).count(),
            "fallos_ultimas_24h": EventoAuditoria.objects.filter(
                accion="LOGIN_FALLIDO", fecha__gte=ahora - timedelta(hours=24)
            ).count(),
            "agronomos_activos": Usuario.objects.filter(rol=Usuario.Rol.AGRONOMO, is_active=True).count(),
            "agricultores_activos": Usuario.objects.filter(rol=Usuario.Rol.AGRICULTOR, is_active=True).count(),
            "agricultores_desactivados": Usuario.objects.filter(rol=Usuario.Rol.AGRICULTOR, is_active=False).count(),
            "sesiones_moviles_vigentes": SesionMovil.objects.filter(expira__gt=ahora).count(),
            "solicitudes_pendientes": SolicitudAgronomo.objects.filter(
                estado=SolicitudAgronomo.Estado.PENDIENTE
            ).count(),
            "parcelas_sin_ubicacion": Parcela.objects.filter(
                Q(latitud__isnull=True) | Q(longitud__isnull=True)
            ).count(),
            "diagnosticos_sin_parcela": Diagnostico.objects.filter(parcela__isnull=True).count(),
            "revisiones_vencidas": Diagnostico.objects.filter(
                estado_revision=E.SOLICITADA,
                fecha_captura__lt=ahora - timedelta(hours=HORAS_SIN_REVISAR),
            ).count(),
        })


class BloqueosListView(APIView):
    permission_classes = [EsAdministrador]

    def get(self, request):
        bloqueos = BloqueoAcceso.objects.filter(
            bloqueado_hasta__gt=timezone.now()
        ).order_by("bloqueado_hasta")
        return Response([
            {
                "usuario": bloqueo.usuario,
                "bloqueado_hasta": bloqueo.bloqueado_hasta,
                "ultimo_fallo": bloqueo.ultimo_fallo,
                "ip": bloqueo.ip,
            }
            for bloqueo in bloqueos
        ])


class BloqueoDesbloquearView(APIView):
    permission_classes = [EsAdministrador]

    def post(self, request, usuario):
        if desbloquear(usuario) == 0:
            raise NotFound("Esta cuenta no tiene fallos de acceso registrados.")
        registrar_accion(request, "BLOQUEO_DESBLOQUEADO", "bloqueo", normalizar_usuario(usuario),
                         f"Acceso desbloqueado para {normalizar_usuario(usuario)}")
        return Response({"desbloqueado": True})


class AuditoriaListView(APIView):
    permission_classes = [EsAdministrador]

    def get(self, request):
        eventos = list(_eventos_filtrados(request.query_params).order_by("-fecha")[:LIMITE_AUDITORIA])
        nombres = _nombres_de(eventos)
        acciones = list(
            EventoAuditoria.objects.order_by("accion").values_list("accion", flat=True).distinct()
        )
        return Response({
            "acciones": acciones,
            "eventos": [
                {
                    "id": evento.id,
                    "fecha": evento.fecha,
                    "accion": evento.accion,
                    "entidad": evento.entidad,
                    "entidad_id": evento.entidad_id,
                    "usuario": nombres.get(evento.usuario_id, evento.usuario_id),
                    "origen": evento.origen,
                    "ip": evento.ip,
                    "detalle": evento.detalle,
                }
                for evento in eventos
            ],
        })


class AuditoriaCsvView(APIView):
    permission_classes = [EsAdministrador]

    def get(self, request):
        eventos = list(_eventos_filtrados(request.query_params).order_by("-fecha")[:LIMITE_CSV])
        nombres = _nombres_de(eventos)
        respuesta = HttpResponse(content_type="text/csv; charset=utf-8")
        respuesta["Content-Disposition"] = 'attachment; filename="auditoria.csv"'
        respuesta.write("\ufeff")  # BOM para que Excel reconozca las tildes
        escritor = csv.writer(respuesta)
        escritor.writerow(["fecha", "accion", "entidad", "entidad_id", "usuario", "origen", "ip", "detalle"])
        for evento in eventos:
            fila = [
                timezone.localtime(evento.fecha).strftime("%Y-%m-%d %H:%M:%S"),
                evento.accion,
                evento.entidad,
                evento.entidad_id,
                nombres.get(evento.usuario_id, evento.usuario_id),
                evento.origen,
                evento.ip,
                evento.detalle,
            ]
            escritor.writerow([_seguro_para_csv(valor) for valor in fila])
        return respuesta


def _solicitud_de(cuenta):
    # Las cuentas creadas a mano por el administrador no tienen solicitud
    return getattr(cuenta, "solicitud_agronomo", None)


class AgronomosListView(APIView):
    permission_classes = [EsAdministrador]

    def get(self, request):
        cuentas = (
            Usuario.objects.filter(rol=Usuario.Rol.AGRONOMO)
            .select_related("solicitud_agronomo")
            .annotate(total_revisiones=Count("revisiones", distinct=True))
            .order_by("username")
        )
        return Response([
            {
                "id": cuenta.id,
                "usuario": cuenta.username,
                "nombre": cuenta.first_name,
                "activo": cuenta.is_active,
                "solicitud_estado": getattr(_solicitud_de(cuenta), "estado", ""),
                "ultimo_acceso": cuenta.last_login,
                "revisiones": cuenta.total_revisiones,
                "es_yo": cuenta.pk == request.user.pk,
            }
            for cuenta in cuentas
        ])


class AgronomoEstadoView(APIView):
    """Activa o desactiva a un agrónomo. Al desactivarlo, su sesión deja de funcionar."""
    permission_classes = [EsAdministrador]

    def post(self, request, usuario_id):
        cuenta = get_object_or_404(Usuario.objects.filter(rol=Usuario.Rol.AGRONOMO), pk=usuario_id)
        activo = request.data.get("activo")
        if not isinstance(activo, bool):
            raise ValidationError({"activo": "Indica true o false."})
        if cuenta.pk == request.user.pk and not activo:
            raise ValidationError({"activo": "No puedes desactivar tu propia cuenta."})
        solicitud = _solicitud_de(cuenta)
        if activo and solicitud is not None and solicitud.estado != SolicitudAgronomo.Estado.APROBADA:
            raise ValidationError({"activo": "Revisa primero la solicitud de este agrónomo en Equipo de agrónomos."})
        cuenta.is_active = activo
        cuenta.save(update_fields=["is_active"])
        registrar_accion(request, "AGRONOMO_ESTADO", "usuario", cuenta.pk,
                         f"Agrónomo {cuenta.username} {'activado' if activo else 'desactivado'}")
        return Response({"id": cuenta.id, "activo": cuenta.is_active})

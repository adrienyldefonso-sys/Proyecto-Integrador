"""Autenticación del panel: límite de intentos, rol de acceso y registro de eventos."""
from datetime import timedelta

from django.utils import timezone

from .models import BloqueoAcceso, EventoAuditoria, Usuario

MAX_INTENTOS = 3
VENTANA = timedelta(minutes=15)  # los fallos se cuentan durante 15 minutos
BLOQUEO = timedelta(minutes=5)   # al tercer fallo, la cuenta queda bloqueada 5 minutos


def normalizar_usuario(usuario):
    return str(usuario).strip().lower()[:150]


def ip_del_cliente(request):
    return request.META.get("REMOTE_ADDR", "")[:45]


def esta_bloqueado(usuario):
    return BloqueoAcceso.objects.filter(
        usuario=normalizar_usuario(usuario), bloqueado_hasta__gt=timezone.now()
    ).exists()


def registrar_fallo(usuario, ip=""):
    ahora = timezone.now()
    registro, _ = BloqueoAcceso.objects.get_or_create(usuario=normalizar_usuario(usuario))
    if registro.ultimo_fallo is None or ahora - registro.ultimo_fallo > VENTANA:
        registro.fallos = 0
    registro.fallos += 1
    registro.ultimo_fallo = ahora
    registro.ip = ip[:45]
    if registro.fallos >= MAX_INTENTOS:
        registro.bloqueado_hasta = ahora + BLOQUEO
        registro.fallos = 0
    registro.save()


def limpiar_intentos(usuario):
    BloqueoAcceso.objects.filter(usuario=normalizar_usuario(usuario)).delete()


def desbloquear(usuario):
    """Quita los fallos y el bloqueo de una cuenta. Devuelve cuántos registros borró."""
    borrados, _ = BloqueoAcceso.objects.filter(usuario=normalizar_usuario(usuario)).delete()
    return borrados


def puede_usar_panel(usuario):
    """Solo agrónomos y superusuarios. Los agricultores usan la app; el grupo de datos usa /admin/."""
    return usuario.is_active and (usuario.is_superuser or usuario.rol == Usuario.Rol.AGRONOMO)


def registrar_evento(accion, *, usuario_id="", ip="", detalle="", entidad="sesion", entidad_id=""):
    EventoAuditoria.objects.create(
        accion=accion,
        entidad=entidad,
        entidad_id=entidad_id or usuario_id or "-",
        usuario_id=usuario_id,
        origen="django",
        ip=ip,
        detalle=detalle[:500],
    )


def registrar_accion(request, accion, entidad, entidad_id, detalle):
    """Acción sensible hecha por el usuario de la sesión, con su IP."""
    registrar_evento(
        accion,
        usuario_id=request.user.id,
        ip=ip_del_cliente(request),
        detalle=detalle,
        entidad=entidad,
        entidad_id=str(entidad_id),
    )

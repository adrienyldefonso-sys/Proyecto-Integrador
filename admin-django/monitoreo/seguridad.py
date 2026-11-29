"""Autenticación del panel: límite de intentos, rol de acceso y registro de eventos."""
import hashlib

from django.core.cache import cache

from .models import EventoAuditoria, Usuario

MAX_INTENTOS = 5
VENTANA_SEGUNDOS = 15 * 60  # los fallos se cuentan durante 15 minutos
BLOQUEO_SEGUNDOS = 5 * 60   # al quinto fallo, la cuenta queda bloqueada 5 minutos


def ip_del_cliente(request):
    return request.META.get("REMOTE_ADDR", "")[:45]


def _clave(usuario):
    return hashlib.sha256(usuario.strip().lower().encode()).hexdigest()


def esta_bloqueado(usuario):
    return cache.get(f"bloqueo:{_clave(usuario)}") is not None


def registrar_fallo(usuario):
    clave = f"intentos:{_clave(usuario)}"
    intentos = cache.get(clave, 0) + 1
    cache.set(clave, intentos, VENTANA_SEGUNDOS)
    if intentos >= MAX_INTENTOS:
        cache.set(f"bloqueo:{_clave(usuario)}", True, BLOQUEO_SEGUNDOS)
        cache.delete(clave)


def limpiar_intentos(usuario):
    cache.delete(f"intentos:{_clave(usuario)}")
    cache.delete(f"bloqueo:{_clave(usuario)}")


def puede_usar_panel(usuario):
    """Solo agrónomos y superusuarios. Los agricultores usan la app móvil."""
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

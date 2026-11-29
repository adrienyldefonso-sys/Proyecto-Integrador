from rest_framework.permissions import BasePermission

from .models import Usuario


class EsAgronomo(BasePermission):
    """Panel del agrónomo: parcelas, alertas y revisiones. El superusuario tiene su propio apartado."""
    message = "Solo un agrónomo puede consultar esta información."

    def has_permission(self, request, view):
        usuario = request.user
        if not (usuario and usuario.is_authenticated):
            return False
        return usuario.rol == Usuario.Rol.AGRONOMO


class EsAdministrador(BasePermission):
    """Administración del sistema (cuentas, accesos, auditoría): solo el superusuario."""
    message = "Solo un administrador puede hacer esto."

    def has_permission(self, request, view):
        usuario = request.user
        return bool(usuario and usuario.is_authenticated and usuario.is_superuser)

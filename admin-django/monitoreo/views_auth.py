"""Inicio y cierre de sesión del panel web."""
from django.contrib.auth import authenticate, login, logout
from django.utils.decorators import method_decorator
from django.views.decorators.csrf import csrf_protect
from rest_framework.permissions import AllowAny, IsAuthenticated
from rest_framework.response import Response
from rest_framework.views import APIView

from .views_registro import mensaje_de_cuenta_pendiente
from .seguridad import (
    esta_bloqueado,
    ip_del_cliente,
    limpiar_intentos,
    puede_usar_panel,
    registrar_evento,
    registrar_fallo,
)


COMO_VALIDOS = ("agronomo", "administrador")

MENSAJE_DE_ROL = {
    "administrador": "Esta cuenta no es de administrador. Elige «Agrónomo» para entrar.",
    "agronomo": "Esta cuenta no es de agrónomo. Elige «Administrador» para entrar.",
}


def _corresponde_a(usuario, como):
    """La cuenta debe ser del rol con el que el usuario eligió entrar."""
    if como == "administrador":
        return usuario.is_superuser
    return usuario.rol == "AGRONOMO"


@method_decorator(csrf_protect, name="dispatch")
class LoginView(APIView):
    permission_classes = [AllowAny]
    authentication_classes = []

    def post(self, request):
        usuario_txt = str(request.data.get("usuario", "")).strip()
        clave = str(request.data.get("clave", ""))
        ip = ip_del_cliente(request)
        como = str(request.data.get("como", "")).strip()
        if como and como not in COMO_VALIDOS:
            return Response({"detail": "Elige cómo entrar: agrónomo o administrador."}, status=400)

        if not usuario_txt or not clave:
            return Response({"detail": "Escribe tu usuario y tu contraseña."}, status=400)

        if esta_bloqueado(usuario_txt):
            registrar_evento("LOGIN_BLOQUEADO", ip=ip, detalle=f"Usuario: {usuario_txt}")
            return Response(
                {"detail": "Demasiados intentos. Espera 5 minutos y vuelve a intentarlo."},
                status=429,
            )

        usuario = authenticate(request, username=usuario_txt, password=clave)
        if usuario is None:
            # Una solicitud de agrónomo sin aprobar no cuenta como intento fallido si la clave es correcta
            pendiente = mensaje_de_cuenta_pendiente(usuario_txt, clave)
            if pendiente:
                registrar_evento("LOGIN_RECHAZADO", ip=ip, detalle=f"Usuario: {usuario_txt}. Solicitud sin aprobar")
                return Response({"detail": pendiente}, status=403)
            registrar_fallo(usuario_txt, ip)
            registrar_evento("LOGIN_FALLIDO", ip=ip, detalle=f"Usuario: {usuario_txt}")
            return Response({"detail": "Usuario o contraseña incorrectos."}, status=401)

        if not puede_usar_panel(usuario):
            registrar_evento("LOGIN_RECHAZADO", usuario_id=usuario.id, ip=ip,
                             detalle="Cuenta sin acceso al panel")
            return Response({"detail": "Esta cuenta no tiene acceso al panel."}, status=403)

        if como and not _corresponde_a(usuario, como):
            registrar_evento("LOGIN_RECHAZADO", usuario_id=usuario.id, ip=ip,
                             detalle=f"Eligió entrar como {como} con otra cuenta")
            return Response({"detail": MENSAJE_DE_ROL[como]}, status=403)

        login(request, usuario)
        limpiar_intentos(usuario_txt)
        registrar_evento("LOGIN_OK", usuario_id=usuario.id, ip=ip, detalle=f"Usuario: {usuario.username}")
        return Response({
            "autenticado": True,
            "usuario": usuario.username,
            "es_agronomo": usuario.rol == "AGRONOMO",
            "es_administrador": usuario.is_superuser,
        })


class LogoutView(APIView):
    permission_classes = [IsAuthenticated]

    def post(self, request):
        usuario = request.user
        registrar_evento("LOGOUT", usuario_id=usuario.id, ip=ip_del_cliente(request),
                         detalle=f"Usuario: {usuario.username}")
        logout(request)
        return Response({"autenticado": False})

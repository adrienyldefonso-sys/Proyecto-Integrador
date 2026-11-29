"""Inicio y cierre de sesión del panel web."""
from django.contrib.auth import authenticate, login, logout
from django.utils.decorators import method_decorator
from django.views.decorators.csrf import csrf_protect
from rest_framework.permissions import AllowAny, IsAuthenticated
from rest_framework.response import Response
from rest_framework.views import APIView

from .seguridad import (
    esta_bloqueado,
    ip_del_cliente,
    limpiar_intentos,
    puede_usar_panel,
    registrar_evento,
    registrar_fallo,
)


@method_decorator(csrf_protect, name="dispatch")
class LoginView(APIView):
    permission_classes = [AllowAny]
    authentication_classes = []

    def post(self, request):
        usuario_txt = str(request.data.get("usuario", "")).strip()
        clave = str(request.data.get("clave", ""))
        ip = ip_del_cliente(request)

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
            registrar_fallo(usuario_txt)
            registrar_evento("LOGIN_FALLIDO", ip=ip, detalle=f"Usuario: {usuario_txt}")
            return Response({"detail": "Usuario o contraseña incorrectos."}, status=401)

        if not puede_usar_panel(usuario):
            registrar_evento("LOGIN_RECHAZADO", usuario_id=usuario.id, ip=ip,
                             detalle="Cuenta sin acceso al panel")
            return Response({"detail": "Esta cuenta no tiene acceso al panel."}, status=403)

        login(request, usuario)
        limpiar_intentos(usuario_txt)
        registrar_evento("LOGIN_OK", usuario_id=usuario.id, ip=ip, detalle=f"Usuario: {usuario.username}")
        return Response({"autenticado": True, "usuario": usuario.username, "es_agronomo": True})


class LogoutView(APIView):
    permission_classes = [IsAuthenticated]

    def post(self, request):
        usuario = request.user
        registrar_evento("LOGOUT", usuario_id=usuario.id, ip=ip_del_cliente(request),
                         detalle=f"Usuario: {usuario.username}")
        logout(request)
        return Response({"autenticado": False})

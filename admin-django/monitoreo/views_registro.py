"""Solicitud de acceso de agrónomos: registro público, revisión del administrador y constancia."""
import mimetypes
import os

from django.contrib.auth.password_validation import validate_password
from django.contrib.auth.validators import UnicodeUsernameValidator
from django.core.exceptions import ValidationError as ErrorDeValidacion
from django.core.validators import RegexValidator
from django.db import transaction
from django.http import FileResponse
from django.shortcuts import get_object_or_404
from django.urls import reverse
from django.utils import timezone
from django.utils.decorators import method_decorator
from django.views.decorators.csrf import csrf_protect
from rest_framework import serializers
from rest_framework.exceptions import NotFound, ValidationError
from rest_framework.permissions import AllowAny
from rest_framework.response import Response
from rest_framework.throttling import ScopedRateThrottle
from rest_framework.views import APIView

from .models import SolicitudAgronomo, Usuario
from .permisos import EsAdministrador
from .seguridad import ip_del_cliente, registrar_accion, registrar_evento

TAMANO_MAXIMO = 5 * 1024 * 1024  # 5 MB
# Extensión permitida y la firma con la que debe empezar el archivo
FIRMAS_PERMITIDAS = {
    ".pdf": b"%PDF-",
    ".png": b"\x89PNG\r\n\x1a\n",
    ".jpg": b"\xff\xd8\xff",
    ".jpeg": b"\xff\xd8\xff",
}
E = SolicitudAgronomo.Estado
VALIDAR_CIP = RegexValidator(r"^\d{5,8}$", "El CIP debe tener entre 5 y 8 números.")


class RegistroAgronomoSerializer(serializers.Serializer):
    usuario = serializers.CharField(max_length=150, validators=[UnicodeUsernameValidator()])
    nombres = serializers.CharField(max_length=150)
    apellidos = serializers.CharField(max_length=150)
    correo = serializers.EmailField(max_length=254)
    clave = serializers.CharField(write_only=True, trim_whitespace=False)
    confirmar_clave = serializers.CharField(write_only=True, trim_whitespace=False)
    cip = serializers.CharField(max_length=8, validators=[VALIDAR_CIP])
    especialidad = serializers.CharField(max_length=120, required=False, allow_blank=True, default="")
    constancia = serializers.FileField()
    declaracion = serializers.BooleanField()

    def validate_usuario(self, valor):
        valor = valor.strip()
        if Usuario.objects.filter(username=valor).exists():
            raise serializers.ValidationError("Ese usuario ya existe. Elige otro.")
        return valor

    def validate_correo(self, valor):
        if Usuario.objects.filter(email__iexact=valor).exists():
            raise serializers.ValidationError("Ese correo ya tiene una cuenta.")
        return valor

    def validate_cip(self, valor):
        if SolicitudAgronomo.objects.filter(cip=valor).exists():
            raise serializers.ValidationError("Ese CIP ya fue registrado.")
        return valor

    def validate_constancia(self, archivo):
        extension = os.path.splitext(archivo.name)[1].lower()
        if extension not in FIRMAS_PERMITIDAS:
            raise serializers.ValidationError("Sube la constancia en PDF, JPG o PNG.")
        if archivo.size > TAMANO_MAXIMO:
            raise serializers.ValidationError("La constancia no puede pesar más de 5 MB.")
        # Se revisa el contenido, no solo el nombre: un archivo renombrado no pasa
        inicio = archivo.read(8)
        archivo.seek(0)
        if not inicio.startswith(FIRMAS_PERMITIDAS[extension]):
            raise serializers.ValidationError("El archivo no es una constancia válida.")
        return archivo

    def validate_declaracion(self, valor):
        if not valor:
            raise serializers.ValidationError("Debes declarar que la información es veraz.")
        return valor

    def validate(self, datos):
        if datos["clave"] != datos["confirmar_clave"]:
            raise serializers.ValidationError({"confirmar_clave": "Las contraseñas no coinciden."})
        # La contraseña se compara con el usuario y el correo para rechazar las demasiado parecidas
        cuenta = Usuario(
            username=datos["usuario"],
            first_name=datos["nombres"],
            last_name=datos["apellidos"],
            email=datos["correo"],
        )
        try:
            validate_password(datos["clave"], user=cuenta)
        except ErrorDeValidacion as error:
            raise serializers.ValidationError({"clave": list(error.messages)})
        return datos


def mensaje_de_cuenta_pendiente(usuario_txt, clave):
    """Si la cuenta de agrónomo aún no está activa y la contraseña es correcta, dice en qué va su solicitud."""
    cuenta = Usuario.objects.filter(
        username=usuario_txt, rol=Usuario.Rol.AGRONOMO, is_active=False
    ).first()
    if cuenta is None or not cuenta.check_password(clave):
        return None
    solicitud = getattr(cuenta, "solicitud_agronomo", None)
    if solicitud is None:
        return None
    if solicitud.estado == E.PENDIENTE:
        return (
            "Tu solicitud de agrónomo está pendiente de revisión por un administrador. "
            "Normalmente demora unos 5 minutos."
        )
    if solicitud.estado == E.RECHAZADA:
        return f"Tu solicitud de agrónomo fue rechazada: {solicitud.motivo_rechazo}"
    return None


def _serializar(solicitud):
    cuenta = solicitud.usuario
    return {
        "id": solicitud.pk,
        "usuario_id": cuenta.pk,
        "usuario": cuenta.username,
        "nombres": cuenta.first_name,
        "apellidos": cuenta.last_name,
        "correo": cuenta.email,
        "cip": solicitud.cip,
        "especialidad": solicitud.especialidad,
        "estado": solicitud.estado,
        "motivo_rechazo": solicitud.motivo_rechazo,
        "creada": solicitud.creada,
        "revisada": solicitud.revisada,
        "revisado_por": solicitud.revisado_por.username if solicitud.revisado_por_id else "",
        "constancia_url": reverse("admin-solicitud-constancia", args=[solicitud.pk]),
    }


@method_decorator(csrf_protect, name="dispatch")
class RegistroAgronomoView(APIView):
    """Pide acceso como agrónomo. La cuenta queda inactiva hasta que un administrador la apruebe."""
    permission_classes = [AllowAny]
    authentication_classes = []
    throttle_classes = [ScopedRateThrottle]
    throttle_scope = "registro_agronomo"

    def post(self, request):
        serializador = RegistroAgronomoSerializer(data=request.data)
        serializador.is_valid(raise_exception=True)
        datos = serializador.validated_data
        with transaction.atomic():
            cuenta = Usuario(
                username=datos["usuario"],
                first_name=datos["nombres"],
                last_name=datos["apellidos"],
                email=datos["correo"],
                rol=Usuario.Rol.AGRONOMO,
                is_active=False,
            )
            cuenta.set_password(datos["clave"])
            cuenta.save()
            solicitud = SolicitudAgronomo.objects.create(
                usuario=cuenta,
                cip=datos["cip"],
                especialidad=datos["especialidad"],
                constancia=datos["constancia"],
            )
        registrar_evento(
            "REGISTRO_AGRONOMO",
            usuario_id=cuenta.pk,
            ip=ip_del_cliente(request),
            detalle=f"Solicitud de agrónomo recibida: {cuenta.username}",
            entidad="usuario",
            entidad_id=cuenta.pk,
        )
        return Response(
            {
                "detail": "Solicitud enviada. Un administrador revisará tu constancia; normalmente demora unos 5 minutos.",
                "estado": solicitud.estado,
            },
            status=201,
        )


class SolicitudesListView(APIView):
    permission_classes = [EsAdministrador]

    def get(self, request):
        solicitudes = SolicitudAgronomo.objects.select_related("usuario", "revisado_por")
        estado = request.query_params.get("estado", "").strip().upper()
        if estado:
            if estado not in E.values:
                raise ValidationError({"estado": "Usa PENDIENTE, APROBADA o RECHAZADA."})
            solicitudes = solicitudes.filter(estado=estado)
        return Response([_serializar(solicitud) for solicitud in solicitudes.order_by("creada")])


class SolicitudAprobarView(APIView):
    permission_classes = [EsAdministrador]

    def post(self, request, solicitud_id):
        solicitud = get_object_or_404(
            SolicitudAgronomo.objects.select_related("usuario", "revisado_por"), pk=solicitud_id
        )
        if solicitud.estado != E.PENDIENTE:
            return Response({"detail": "Esta solicitud ya fue revisada."}, status=400)
        with transaction.atomic():
            cuenta = solicitud.usuario
            cuenta.is_active = True
            cuenta.save(update_fields=["is_active"])
            solicitud.estado = E.APROBADA
            solicitud.revisada = timezone.now()
            solicitud.revisado_por = request.user
            solicitud.motivo_rechazo = ""
            solicitud.save(update_fields=["estado", "revisada", "revisado_por", "motivo_rechazo"])
        registrar_accion(request, "SOLICITUD_APROBADA", "solicitud_agronomo", solicitud.pk,
                         f"Agrónomo aprobado: {cuenta.username}")
        return Response(_serializar(solicitud))


class SolicitudRechazarView(APIView):
    permission_classes = [EsAdministrador]

    def post(self, request, solicitud_id):
        solicitud = get_object_or_404(
            SolicitudAgronomo.objects.select_related("usuario", "revisado_por"), pk=solicitud_id
        )
        if solicitud.estado != E.PENDIENTE:
            return Response({"detail": "Esta solicitud ya fue revisada."}, status=400)
        motivo = str(request.data.get("motivo", "")).strip()
        if len(motivo) < 5:
            raise ValidationError({"motivo": "Escribe el motivo del rechazo (mínimo 5 letras)."})
        if len(motivo) > 300:
            raise ValidationError({"motivo": "El motivo no puede tener más de 300 letras."})
        with transaction.atomic():
            cuenta = solicitud.usuario
            cuenta.is_active = False
            cuenta.save(update_fields=["is_active"])
            solicitud.estado = E.RECHAZADA
            solicitud.motivo_rechazo = motivo
            solicitud.revisada = timezone.now()
            solicitud.revisado_por = request.user
            solicitud.save(update_fields=["estado", "motivo_rechazo", "revisada", "revisado_por"])
        registrar_accion(request, "SOLICITUD_RECHAZADA", "solicitud_agronomo", solicitud.pk,
                         f"Solicitud de {cuenta.username} rechazada")
        return Response(_serializar(solicitud))


class SolicitudConstanciaView(APIView):
    """Muestra la constancia. Solo el administrador la ve; no está en una carpeta pública."""
    permission_classes = [EsAdministrador]

    def get(self, request, solicitud_id):
        solicitud = get_object_or_404(SolicitudAgronomo, pk=solicitud_id)
        if not solicitud.constancia:
            raise NotFound("Esta solicitud no tiene constancia.")
        try:
            archivo = solicitud.constancia.open("rb")
        except FileNotFoundError:
            raise NotFound("La constancia ya no está en el servidor.")
        tipo = mimetypes.guess_type(solicitud.constancia.name)[0] or "application/octet-stream"
        respuesta = FileResponse(archivo, content_type=tipo)
        respuesta["Cache-Control"] = "no-store"
        return respuesta

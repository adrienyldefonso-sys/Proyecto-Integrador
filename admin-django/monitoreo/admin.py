import csv

from django.contrib import admin
from django.contrib.auth.admin import UserAdmin
from django.http import HttpResponse
from django.utils import timezone

from .models import BloqueoAcceso, Diagnostico, EventoAuditoria, Parcela, SesionMovil, Usuario
from .seguridad import desbloquear, registrar_accion


def _csv(nombre, encabezados, filas):
    respuesta = HttpResponse(content_type="text/csv; charset=utf-8")
    respuesta["Content-Disposition"] = f'attachment; filename="{nombre}.csv"'
    respuesta.write("\ufeff")
    escritor = csv.writer(respuesta)
    escritor.writerow(encabezados)
    for fila in filas:
        escritor.writerow([_neutral(valor) for valor in fila])
    return respuesta


def _neutral(valor):
    texto = "" if valor is None else str(valor)
    return "'" + texto if texto[:1] in ("=", "+", "-", "@") else texto


@admin.register(Usuario)
class UsuarioAdmin(UserAdmin):
    """El administrador de datos solo ve a los agricultores, para asignarles parcelas. No cambia cuentas."""
    list_display = (
        "username", "email", "first_name",
        "last_name", "rol", "is_staff"
    )
    list_filter = ("rol", "is_staff")
    actions = ["desbloquear_acceso", "cerrar_sesiones_moviles"]

    def get_queryset(self, request):
        qs = super().get_queryset(request)
        if request.user.is_superuser:
            return qs
        return qs.filter(rol=Usuario.Rol.AGRICULTOR)

    def has_add_permission(self, request):
        return request.user.is_superuser

    def has_change_permission(self, request, obj=None):
        return request.user.is_superuser

    def has_delete_permission(self, request, obj=None):
        return request.user.is_superuser

    def get_actions(self, request):
        acciones = super().get_actions(request)
        return acciones if request.user.is_superuser else {}

    @admin.action(description="Desbloquear el acceso al panel")
    def desbloquear_acceso(self, request, queryset):
        for cuenta in queryset:
            desbloquear(cuenta.username)
            registrar_accion(request, "BLOQUEO_DESBLOQUEADO", "usuario", cuenta.pk,
                             f"Acceso desbloqueado para {cuenta.username}")
        self.message_user(request, f"Acceso desbloqueado en {queryset.count()} cuenta(s).")

    @admin.action(description="Cerrar las sesiones de la app móvil")
    def cerrar_sesiones_moviles(self, request, queryset):
        for cuenta in queryset:
            cerradas, _ = SesionMovil.objects.filter(usuario=cuenta).delete()
            registrar_accion(request, "CUENTA_CERRAR_SESIONES", "usuario", cuenta.pk,
                             f"Sesiones móviles cerradas de {cuenta.username}: {cerradas}")
        self.message_user(request, f"Sesiones móviles cerradas en {queryset.count()} cuenta(s).")


@admin.register(BloqueoAcceso)
class BloqueoAccesoAdmin(admin.ModelAdmin):
    list_display = ("usuario", "fallos", "ultimo_fallo", "bloqueado_hasta", "ip")
    search_fields = ("usuario",)
    actions = ["desbloquear_seleccion"]

    def has_add_permission(self, request):
        return False

    def has_change_permission(self, request, obj=None):
        return False

    def has_delete_permission(self, request, obj=None):
        return request.user.is_superuser

    @admin.action(description="Desbloquear las cuentas seleccionadas")
    def desbloquear_seleccion(self, request, queryset):
        for registro in queryset:
            desbloquear(registro.usuario)
            registrar_accion(request, "BLOQUEO_DESBLOQUEADO", "bloqueo", registro.usuario,
                             f"Acceso desbloqueado para {registro.usuario}")
        self.message_user(request, f"Acceso desbloqueado en {queryset.count()} cuenta(s).")


@admin.register(Parcela)
class ParcelaAdmin(admin.ModelAdmin):
    list_display = (
        "nombre", "usuario", "cultivo", "creada_por", "fecha_creacion"
    )
    search_fields = (
        "nombre", "usuario__username", "cultivo"
    )
    list_filter = ("fecha_creacion",)
    readonly_fields = ("creada_por",)
    actions = ["exportar_csv"]

    def formfield_for_foreignkey(self, db_field, request, **kwargs):
        # Las parcelas solo se asignan a agricultores
        if db_field.name == "usuario":
            kwargs["queryset"] = Usuario.objects.filter(rol=Usuario.Rol.AGRICULTOR)
        return super().formfield_for_foreignkey(db_field, request, **kwargs)

    def save_model(self, request, obj, form, change):
        if not change:
            obj.creada_por = request.user
        super().save_model(request, obj, form, change)
        accion = "PARCELA_EDITADA" if change else "PARCELA_CREADA"
        registrar_accion(request, accion, "parcela", obj.pk, f"{obj.nombre} de {obj.usuario.username}")

    @admin.action(description="Exportar las parcelas seleccionadas a CSV")
    def exportar_csv(self, request, queryset):
        filas = [
            (p.id, p.nombre, p.cultivo, p.referencia, p.latitud, p.longitud,
             p.usuario.username, p.creada_por.username if p.creada_por else "", p.fecha_creacion)
            for p in queryset.select_related("usuario", "creada_por")
        ]
        return _csv("parcelas", ["id", "nombre", "cultivo", "referencia", "latitud", "longitud",
                                 "usuario", "creada_por", "fecha_creacion"], filas)


@admin.register(Diagnostico)
class DiagnosticoAdmin(admin.ModelAdmin):
    list_display = (
        "plaga_detectada", "usuario", "parcela",
        "confianza", "nivel_severidad", "fecha_captura",
        "estado_revision"
    )
    search_fields = (
        "plaga_detectada",
        "usuario__username",
        "parcela__nombre"
    )
    list_filter = ("nivel_severidad", "estado_revision", "fecha_captura")
    actions = ["exportar_csv"]

    def get_readonly_fields(self, request, obj=None):
        if request.user.is_superuser:
            return ()
        # La revisión es del agrónomo: el administrador de datos solo corrige el resto
        return ("estado_revision", "etiqueta_validada", "observacion_agronomo",
                "fecha_revision", "revisado_por")

    def save_model(self, request, obj, form, change):
        super().save_model(request, obj, form, change)
        registrar_accion(request, "DIAGNOSTICO_EDITADO", "diagnostico", obj.pk,
                         f"{obj.plaga_detectada} de {obj.usuario.username}")

    @admin.action(description="Exportar los diagnósticos seleccionados a CSV")
    def exportar_csv(self, request, queryset):
        filas = [
            (d.id, timezone.localtime(d.fecha_captura).strftime("%Y-%m-%d %H:%M"), d.usuario.username,
             d.parcela.nombre if d.parcela_id else "", d.plaga_detectada, d.confianza,
             d.nivel_severidad, d.estado_revision)
            for d in queryset.select_related("usuario", "parcela")
        ]
        return _csv("diagnosticos", ["id", "fecha", "usuario", "parcela", "plaga", "confianza",
                                     "severidad", "revision"], filas)


@admin.register(EventoAuditoria)
class EventoAuditoriaAdmin(admin.ModelAdmin):
    list_display = (
        "fecha", "accion", "entidad",
        "entidad_id", "usuario_id", "origen"
    )
    list_filter = ("accion", "origen")
    search_fields = ("entidad_id", "usuario_id")
    actions = ["exportar_csv"]

    def has_add_permission(self, request):
        return False

    def has_change_permission(self, request, obj=None):
        return False

    def has_delete_permission(self, request, obj=None):
        return False

    @admin.action(description="Exportar los eventos seleccionados a CSV")
    def exportar_csv(self, request, queryset):
        filas = [
            (timezone.localtime(e.fecha).strftime("%Y-%m-%d %H:%M:%S"), e.accion, e.entidad,
             e.entidad_id, e.usuario_id, e.origen, e.ip, e.detalle)
            for e in queryset
        ]
        return _csv("auditoria", ["fecha", "accion", "entidad", "entidad_id", "usuario_id",
                                  "origen", "ip", "detalle"], filas)

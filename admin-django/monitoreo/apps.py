from django.apps import AppConfig
from django.contrib import admin
from django.db.models.signals import post_migrate

GRUPO_DATOS = "Administrador de datos"

# Lo que puede hacer el administrador de datos en /admin/: crear y editar parcelas y corregir diagnósticos.
# No puede borrar, cambiar roles, ver la auditoría ni revisar diagnósticos (eso es del agrónomo).
PERMISOS_DATOS = [
    "view_parcela", "add_parcela", "change_parcela",
    "view_diagnostico", "change_diagnostico",
    "view_usuario",
]


def puede_entrar_al_admin(request):
    """Entra a /admin/ el superusuario o un administrador de datos del grupo. El agrónomo y el agricultor no."""
    from .models import Usuario

    usuario = request.user
    if not (usuario.is_active and usuario.is_staff):
        return False
    if usuario.is_superuser:
        return True
    return (
        usuario.rol == Usuario.Rol.ADMINISTRADOR_DATOS
        and usuario.groups.filter(name=GRUPO_DATOS).exists()
    )


def crear_grupo_datos(sender, **kwargs):
    from django.contrib.auth.models import Group, Permission

    grupo, _ = Group.objects.get_or_create(name=GRUPO_DATOS)
    permisos = Permission.objects.filter(
        content_type__app_label="monitoreo", codename__in=PERMISOS_DATOS
    )
    grupo.permissions.set(permisos)


class MonitoreoConfig(AppConfig):
    name = "monitoreo"

    def ready(self):
        admin.site.has_permission = puede_entrar_al_admin
        post_migrate.connect(crear_grupo_datos, sender=self)

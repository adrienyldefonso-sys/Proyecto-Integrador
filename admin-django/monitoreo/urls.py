from django.urls import path
from . import views
from .views_administracion import (
    AgronomoEstadoView,
    AgronomosListView,
    AuditoriaCsvView,
    AuditoriaListView,
    BloqueoDesbloquearView,
    BloqueosListView,
    ResumenAdminView,
)
from .views_alertas import AlertasView
from .views_auth import LoginView, LogoutView
from .views_metricas import MetricasView
from .views_registro import (
    RegistroAgronomoView,
    SolicitudAprobarView,
    SolicitudConstanciaView,
    SolicitudesListView,
    SolicitudRechazarView,
)
from .views_revision import RevisarDiagnosticoView, RevisionesListView, SesionView
from .views_usuarios import (
    UsuarioCerrarSesionesView,
    UsuarioDetalleView,
    UsuarioEstadoView,
    UsuariosListView,
)
from .views_vigilancia import (
    BrotesView,
    ComunicadoBorrarView,
    ComunicadoDesactivarView,
    ComunicadosView,
    ParcelasMapaView,
    RendimientoView,
)

urlpatterns = [
    path("parcelas/", views.ParcelaListView.as_view(), name="parcelas"),
    path(
        "parcelas/<str:parcela_id>/historial/",
        views.HistorialParcelaView.as_view(),
        name="historial-parcela",
    ),
    path("alertas/", AlertasView.as_view(), name="alertas"),
    path("metricas/", MetricasView.as_view(), name="metricas"),
    path("sesion/", SesionView.as_view(), name="sesion"),
    path("login/", LoginView.as_view(), name="login"),
    path("registro/agronomo/", RegistroAgronomoView.as_view(), name="registro-agronomo"),
    path("logout/", LogoutView.as_view(), name="logout"),
    path("revisiones/", RevisionesListView.as_view(), name="revisiones"),
    path(
        "diagnosticos/<str:diagnostico_id>/revision/",
        RevisarDiagnosticoView.as_view(),
        name="revisar-diagnostico",
    ),
    path("usuarios/", UsuariosListView.as_view(), name="usuarios"),
    path("usuarios/<str:usuario_id>/", UsuarioDetalleView.as_view(), name="usuario-detalle"),
    path("usuarios/<str:usuario_id>/estado/", UsuarioEstadoView.as_view(), name="usuario-estado"),
    path(
        "usuarios/<str:usuario_id>/cerrar-sesiones/",
        UsuarioCerrarSesionesView.as_view(),
        name="usuario-cerrar-sesiones",
    ),
    # Funciones del administrador
    path("administracion/resumen/", ResumenAdminView.as_view(), name="admin-resumen"),
    path("administracion/bloqueos/", BloqueosListView.as_view(), name="admin-bloqueos"),
    path(
        "administracion/bloqueos/<str:usuario>/desbloquear/",
        BloqueoDesbloquearView.as_view(),
        name="admin-desbloquear",
    ),
    path("administracion/auditoria/", AuditoriaListView.as_view(), name="admin-auditoria"),
    path("administracion/auditoria.csv", AuditoriaCsvView.as_view(), name="admin-auditoria-csv"),
    path("administracion/agronomos/", AgronomosListView.as_view(), name="admin-agronomos"),
    path(
        "administracion/agronomos/<str:usuario_id>/estado/",
        AgronomoEstadoView.as_view(),
        name="admin-agronomo-estado",
    ),
    path("administracion/solicitudes/", SolicitudesListView.as_view(), name="admin-solicitudes"),
    path(
        "administracion/solicitudes/<str:solicitud_id>/aprobar/",
        SolicitudAprobarView.as_view(),
        name="admin-solicitud-aprobar",
    ),
    path(
        "administracion/solicitudes/<str:solicitud_id>/rechazar/",
        SolicitudRechazarView.as_view(),
        name="admin-solicitud-rechazar",
    ),
    path(
        "administracion/solicitudes/<str:solicitud_id>/constancia/",
        SolicitudConstanciaView.as_view(),
        name="admin-solicitud-constancia",
    ),
    path("administracion/brotes/", BrotesView.as_view(), name="admin-brotes"),
    path("administracion/rendimiento/", RendimientoView.as_view(), name="admin-rendimiento"),
    path("administracion/parcelas/", ParcelasMapaView.as_view(), name="admin-parcelas"),
    path("administracion/comunicados/", ComunicadosView.as_view(), name="admin-comunicados"),
    path(
        "administracion/comunicados/<str:comunicado_id>/desactivar/",
        ComunicadoDesactivarView.as_view(),
        name="admin-comunicado-desactivar",
    ),
    path(
        "administracion/comunicados/<str:comunicado_id>/",
        ComunicadoBorrarView.as_view(),
        name="admin-comunicado-borrar",
    ),
]

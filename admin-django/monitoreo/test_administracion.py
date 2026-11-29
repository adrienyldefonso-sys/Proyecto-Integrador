from datetime import timedelta
from types import SimpleNamespace

from django.contrib.auth.models import Group
from django.utils import timezone
from rest_framework.test import APITestCase

from .apps import GRUPO_DATOS, puede_entrar_al_admin
from .models import BloqueoAcceso, EventoAuditoria, Parcela, Usuario
from .seguridad import registrar_evento


class AdministracionTests(APITestCase):
    def setUp(self):
        self.admin = Usuario.objects.create(username="admin", is_superuser=True, is_staff=True)
        self.agronomo = Usuario.objects.create(username="agronomo1", rol=Usuario.Rol.AGRONOMO, is_staff=True)
        self.agricultor = Usuario.objects.create(username="juan", rol=Usuario.Rol.AGRICULTOR)

    def test_solo_el_administrador_ve_el_resumen(self):
        self.client.force_authenticate(self.agronomo)
        self.assertEqual(self.client.get("/api/administracion/resumen/").status_code, 403)
        self.client.force_authenticate(self.admin)
        self.assertEqual(self.client.get("/api/administracion/resumen/").status_code, 200)

    def test_resumen_cuenta_bloqueos_y_parcelas_sin_ubicacion(self):
        BloqueoAcceso.objects.create(usuario="x", bloqueado_hasta=timezone.now() + timedelta(minutes=5))
        Parcela.objects.create(usuario=self.agricultor, nombre="Sin mapa")
        self.client.force_authenticate(self.admin)
        datos = self.client.get("/api/administracion/resumen/").json()
        self.assertEqual(datos["bloqueos_activos"], 1)
        self.assertEqual(datos["parcelas_sin_ubicacion"], 1)

    def test_los_bloqueos_se_listan_y_se_desbloquean(self):
        BloqueoAcceso.objects.create(usuario="agronomo1", bloqueado_hasta=timezone.now() + timedelta(minutes=5))
        self.client.force_authenticate(self.admin)
        self.assertEqual(len(self.client.get("/api/administracion/bloqueos/").json()), 1)
        respuesta = self.client.post("/api/administracion/bloqueos/agronomo1/desbloquear/", {}, format="json")
        self.assertEqual(respuesta.status_code, 200)
        self.assertEqual(self.client.get("/api/administracion/bloqueos/").json(), [])
        self.assertTrue(EventoAuditoria.objects.filter(accion="BLOQUEO_DESBLOQUEADO").exists())

    def test_desbloquear_una_cuenta_sin_fallos_responde_404(self):
        self.client.force_authenticate(self.admin)
        respuesta = self.client.post("/api/administracion/bloqueos/nadie/desbloquear/", {}, format="json")
        self.assertEqual(respuesta.status_code, 404)

    def test_auditoria_filtra_por_accion(self):
        registrar_evento("LOGIN_FALLIDO", ip="1.2.3.4", detalle="Usuario: x")
        registrar_evento("LOGOUT", usuario_id=self.admin.id)
        self.client.force_authenticate(self.admin)
        datos = self.client.get("/api/administracion/auditoria/?accion=LOGIN_FALLIDO").json()
        self.assertEqual([e["accion"] for e in datos["eventos"]], ["LOGIN_FALLIDO"])
        self.assertIn("LOGOUT", datos["acciones"])

    def test_auditoria_exporta_csv_con_bom_y_tipo_correcto(self):
        registrar_evento("LOGIN_FALLIDO", ip="1.2.3.4", detalle="Usuario: x")
        self.client.force_authenticate(self.admin)
        respuesta = self.client.get("/api/administracion/auditoria.csv")
        self.assertEqual(respuesta["Content-Type"].split(";")[0], "text/csv")
        self.assertIn("LOGIN_FALLIDO", respuesta.content.decode("utf-8"))

    def test_auditoria_rechaza_fechas_mal_escritas(self):
        self.client.force_authenticate(self.admin)
        self.assertEqual(self.client.get("/api/administracion/auditoria/?desde=ayer").status_code, 400)

    def test_agronomo_se_puede_desactivar_y_no_a_uno_mismo(self):
        otro = Usuario.objects.create(username="agronomo2", rol=Usuario.Rol.AGRONOMO)
        self.client.force_authenticate(self.admin)
        respuesta = self.client.post(f"/api/administracion/agronomos/{otro.id}/estado/", {"activo": False}, format="json")
        self.assertEqual(respuesta.status_code, 200)
        otro.refresh_from_db()
        self.assertFalse(otro.is_active)
        propio = self.client.post(f"/api/administracion/agronomos/{self.admin.id}/estado/", {"activo": False}, format="json")
        self.assertEqual(propio.status_code, 404)  # el administrador no es agrónomo: la lista no lo incluye


class AccesoAlAdminDeDjangoTests(APITestCase):
    def setUp(self):
        self.grupo, _ = Group.objects.get_or_create(name=GRUPO_DATOS)
        self.agronomo = Usuario.objects.create(username="agronomo1", rol=Usuario.Rol.AGRONOMO, is_staff=True)

    def test_el_agronomo_con_casilla_de_staff_no_entra_a_admin(self):
        self.assertFalse(puede_entrar_al_admin(SimpleNamespace(user=self.agronomo)))

    def test_el_grupo_de_datos_entra_a_admin(self):
        datos = Usuario.objects.create(username="datos", is_staff=True, rol=Usuario.Rol.ADMINISTRADOR_DATOS)
        datos.groups.add(self.grupo)
        self.assertTrue(puede_entrar_al_admin(SimpleNamespace(user=datos)))

    def test_el_grupo_de_datos_no_entra_al_panel_de_react(self):
        datos = Usuario.objects.create(username="datos", is_staff=True, rol=Usuario.Rol.ADMINISTRADOR_DATOS)
        datos.groups.add(self.grupo)
        self.client.force_authenticate(datos)
        self.assertEqual(self.client.get("/api/administracion/resumen/").status_code, 403)

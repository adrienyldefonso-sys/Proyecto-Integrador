from rest_framework.test import APITestCase

from .models import Usuario


class SeparacionDeRolesTests(APITestCase):
    """Cada cuenta usa su apartado: el agrónomo, sus revisiones; el administrador, la administración."""

    def setUp(self):
        self.agricultor = Usuario.objects.create(username="juan", rol=Usuario.Rol.AGRICULTOR)
        self.agronomo = Usuario.objects.create(
            username="agronomo1", rol=Usuario.Rol.AGRONOMO, is_staff=True
        )
        self.administrador = Usuario.objects.create(
            username="admin", is_superuser=True, is_staff=True
        )

    def _estado(self, cuenta, ruta):
        self.client.force_authenticate(cuenta)
        return self.client.get(ruta).status_code

    def test_el_agronomo_usa_su_panel_y_no_la_administracion(self):
        for ruta in ("/api/parcelas/", "/api/alertas/", "/api/revisiones/"):
            self.assertEqual(self._estado(self.agronomo, ruta), 200, ruta)
        for ruta in (
            "/api/usuarios/",
            "/api/administracion/resumen/",
            "/api/administracion/bloqueos/",
            "/api/administracion/auditoria/",
            "/api/administracion/agronomos/",
        ):
            self.assertEqual(self._estado(self.agronomo, ruta), 403, ruta)

    def test_el_administrador_no_usa_el_panel_del_agronomo(self):
        for ruta in ("/api/parcelas/", "/api/alertas/", "/api/revisiones/"):
            self.assertEqual(self._estado(self.administrador, ruta), 403, ruta)

    def test_el_administrador_usa_su_apartado(self):
        for ruta in (
            "/api/usuarios/",
            "/api/administracion/resumen/",
            "/api/administracion/bloqueos/",
            "/api/administracion/auditoria/",
            "/api/administracion/agronomos/",
        ):
            self.assertEqual(self._estado(self.administrador, ruta), 200, ruta)

    def test_el_agricultor_no_entra_a_ninguno(self):
        for ruta in ("/api/parcelas/", "/api/usuarios/", "/api/administracion/resumen/"):
            self.assertEqual(self._estado(self.agricultor, ruta), 403, ruta)

    def test_la_sesion_indica_el_rol(self):
        self.client.force_authenticate(self.agronomo)
        datos = self.client.get("/api/sesion/").json()
        self.assertTrue(datos["es_agronomo"])
        self.assertFalse(datos["es_administrador"])

        self.client.force_authenticate(self.administrador)
        datos = self.client.get("/api/sesion/").json()
        self.assertFalse(datos["es_agronomo"])
        self.assertTrue(datos["es_administrador"])


class LoginPorRolTests(APITestCase):
    """Cada cuenta entra solo con el rol que elige en el formulario."""

    def setUp(self):
        self.agronomo = Usuario.objects.create_user(
            username="agronomo1", password="clave-segura-1", rol=Usuario.Rol.AGRONOMO, is_staff=True
        )
        self.administrador = Usuario.objects.create_superuser(
            username="admin2", password="clave-segura-2"
        )

    def _entrar(self, usuario, clave, como):
        return self.client.post(
            "/api/login/", {"usuario": usuario, "clave": clave, "como": como}, format="json"
        )

    def test_el_agronomo_entra_como_agronomo(self):
        respuesta = self._entrar("agronomo1", "clave-segura-1", "agronomo")
        self.assertEqual(respuesta.status_code, 200)
        self.assertTrue(respuesta.json()["es_agronomo"])

    def test_el_administrador_entra_como_administrador(self):
        respuesta = self._entrar("admin2", "clave-segura-2", "administrador")
        self.assertEqual(respuesta.status_code, 200)
        self.assertTrue(respuesta.json()["es_administrador"])

    def test_el_agronomo_no_entra_como_administrador(self):
        respuesta = self._entrar("agronomo1", "clave-segura-1", "administrador")
        self.assertEqual(respuesta.status_code, 403)

    def test_el_administrador_no_entra_como_agronomo(self):
        respuesta = self._entrar("admin2", "clave-segura-2", "agronomo")
        self.assertEqual(respuesta.status_code, 403)

    def test_rol_desconocido_responde_400(self):
        respuesta = self._entrar("agronomo1", "clave-segura-1", "agricultor")
        self.assertEqual(respuesta.status_code, 400)

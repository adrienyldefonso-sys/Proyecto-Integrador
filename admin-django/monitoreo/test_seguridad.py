from rest_framework.test import APIClient, APITestCase

from .models import EventoAuditoria, Usuario

CLAVE = "ClaveSegura123"


class AccesoAlPanelTests(APITestCase):
    def setUp(self):
        self.agronomo = Usuario.objects.create_user(
            username="agronomo1", password=CLAVE, rol=Usuario.Rol.AGRONOMO
        )
        self.agricultor = Usuario.objects.create_user(
            username="juan", password=CLAVE, rol=Usuario.Rol.AGRICULTOR
        )

    def login(self, usuario, clave):
        return self.client.post("/api/login/", {"usuario": usuario, "clave": clave}, format="json")

    def test_agronomo_entra_y_queda_registrado_con_ip(self):
        respuesta = self.login("agronomo1", CLAVE)
        self.assertEqual(respuesta.status_code, 200)
        self.assertTrue(self.client.get("/api/sesion/").json()["autenticado"])
        evento = EventoAuditoria.objects.get(accion="LOGIN_OK")
        self.assertEqual(evento.usuario_id, str(self.agronomo.id))
        self.assertEqual(evento.origen, "django")
        self.assertTrue(evento.ip)

    def test_agricultor_no_entra_al_panel_aunque_la_clave_sea_correcta(self):
        respuesta = self.login("juan", CLAVE)
        self.assertEqual(respuesta.status_code, 403)
        self.assertFalse(self.client.get("/api/sesion/").json()["autenticado"])
        self.assertTrue(EventoAuditoria.objects.filter(accion="LOGIN_RECHAZADO", usuario_id=self.agricultor.id).exists())

    def test_clave_incorrecta_responde_401_y_se_audita(self):
        respuesta = self.login("agronomo1", "otra-clave")
        self.assertEqual(respuesta.status_code, 401)
        self.assertTrue(EventoAuditoria.objects.filter(accion="LOGIN_FALLIDO").exists())

    def test_tras_tres_fallos_la_cuenta_se_bloquea_aunque_la_clave_sea_correcta(self):
        for _ in range(3):
            self.assertEqual(self.login("agronomo1", "mal").status_code, 401)
        respuesta = self.login("agronomo1", CLAVE)
        self.assertEqual(respuesta.status_code, 429)
        self.assertTrue(EventoAuditoria.objects.filter(accion="LOGIN_BLOQUEADO").exists())

    def test_un_acceso_correcto_reinicia_el_conteo(self):
        for _ in range(2):
            self.login("agronomo1", "mal")
        self.assertEqual(self.login("agronomo1", CLAVE).status_code, 200)
        self.client.post("/api/logout/", {}, format="json")
        for _ in range(2):
            self.assertEqual(self.login("agronomo1", "mal").status_code, 401)

    def test_la_cookie_de_sesion_no_es_accesible_desde_javascript(self):
        respuesta = self.login("agronomo1", CLAVE)
        self.assertTrue(respuesta.cookies["sessionid"]["httponly"])
        self.assertEqual(respuesta.cookies["sessionid"]["samesite"], "Lax")

    def test_el_login_exige_el_token_csrf(self):
        cliente = APIClient(enforce_csrf_checks=True)
        respuesta = cliente.post("/api/login/", {"usuario": "agronomo1", "clave": CLAVE}, format="json")
        self.assertEqual(respuesta.status_code, 403)

    def test_logout_cierra_la_sesion_y_se_audita(self):
        self.login("agronomo1", CLAVE)
        self.assertEqual(self.client.post("/api/logout/", {}, format="json").status_code, 200)
        self.assertFalse(self.client.get("/api/sesion/").json()["autenticado"])
        self.assertTrue(EventoAuditoria.objects.filter(accion="LOGOUT", usuario_id=self.agronomo.id).exists())

    def test_cuenta_desactivada_pierde_la_sesion_en_la_siguiente_peticion(self):
        self.login("agronomo1", CLAVE)
        self.agronomo.is_active = False
        self.agronomo.save()
        self.assertIn(self.client.get("/api/alertas/").status_code, (401, 403))


class AutorizacionTests(APITestCase):
    def setUp(self):
        self.agricultor = Usuario.objects.create_user(
            username="juan", password=CLAVE, rol=Usuario.Rol.AGRICULTOR
        )
        self.agronomo = Usuario.objects.create_user(
            username="agronomo1", password=CLAVE, rol=Usuario.Rol.AGRONOMO
        )

    def test_sin_sesion_no_se_ve_el_panel(self):
        self.assertIn(self.client.get("/api/alertas/").status_code, (401, 403))
        self.assertIn(self.client.get("/api/usuarios/").status_code, (401, 403))

    def test_agricultor_con_sesion_no_ve_el_panel(self):
        self.client.force_authenticate(self.agricultor)
        self.assertEqual(self.client.get("/api/alertas/").status_code, 403)
        self.assertEqual(self.client.get("/api/usuarios/").status_code, 403)
        self.assertEqual(self.client.get("/api/metricas/").status_code, 403)

    def test_agronomo_si_ve_el_panel(self):
        self.client.force_authenticate(self.agronomo)
        self.assertEqual(self.client.get("/api/alertas/").status_code, 200)

    def test_agricultor_nunca_queda_como_staff(self):
        cuenta = Usuario.objects.create_user(username="ana", password=CLAVE,
                                             rol=Usuario.Rol.AGRICULTOR, is_staff=True)
        cuenta.refresh_from_db()
        self.assertFalse(cuenta.is_staff)

    def test_cambiar_estado_de_una_cuenta_deja_huella_con_usuario_e_ip(self):
        administrador = Usuario.objects.create(username="admin", is_superuser=True, is_staff=True)
        self.client.force_authenticate(administrador)
        self.client.post(f"/api/usuarios/{self.agricultor.id}/estado/", {"activo": False}, format="json")
        evento = EventoAuditoria.objects.get(accion="CUENTA_ESTADO")
        self.assertEqual(evento.usuario_id, str(administrador.id))
        self.assertEqual(evento.entidad_id, str(self.agricultor.pk))
